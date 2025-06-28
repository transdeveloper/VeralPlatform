#!/bin/bash

#
# Copyright (c) 2025 TheFinnaCompany Ltd. All rights reserved.
#
# By accessing, using, or modifying this file, you acknowledge and agree that:
# 1. All intellectual property rights, including copyright, are owned by TheFinnaCompany Ltd.
# 2. This file is intended for internal use only within TheFinnaCompany Ltd, and any unauthorized use, distribution, or modification is prohibited.
# 3. Any contributions made to this file, whether through code, documentation, or other content, are considered the exclusive property of TheFinnaCompany Ltd.
# 4. Internal agreements, including confidentiality and non-disclosure obligations, apply to all use of this file.
# 5. Unauthorized disclosure or use of this file outside of TheFinnaCompany Ltd may result in legal consequences.
#
# For inquiries or clarifications, please refer to the internal policies or contact corp@finnacloud.net
#

# Ensure required directory exists
ensure_directory() {
    local dir=$1
    if [ ! -d "$dir" ]; then
        mkdir -p "$dir"
    fi
}

# Ensure Java 21 is installed
ensure_java21() {
    if ! java --version 2>&1 | grep -q "openjdk 21"; then
        sudo -u root yum update -q -y
        sudo -u root yum install -y java-21-openjdk > /dev/null
    fi
}

doesjavaexist() {
  if ! command -v java > /dev/null; then
    sudo -u root yum install -y java-21-openjdk > /dev/null
  fi
}

ensure_wget() {
    if ! command -v wget > /dev/null; then
        sudo -u root yum install -y wget > /dev/null
    fi
}

ensure_curl() {
    if ! command -v curl > /dev/null; then
        sudo -u root yum install -y curl > /dev/null
    fi
}

# Fetch build information from Jenkins
fetch_build_info() {
    local username=$1
    local password=$2
    local url=$3
    curl --silent --user "$username:$password" "$url"
}

# Extract data from XML
extract_from_xml() {
    local xml=$1
    local key=$2
    echo "$xml" | grep -oPm1 "(?<=<$key>)[^<]+"
}

# Download artifact if missing
download_artifact() {
    local url=$1
    local output_file=$2
    wget --auth-no-challenge --user="$username" --password="$password" "$url" -O "$output_file"
}

# Main script logic
main() {
    local base_dir="/home/ec2-user/veral"
    local username="{insert_jenkins_username}"
    local password="{insert_jenkins_legacy_token}"
    local jenkins_url="https://jenkins.thefinna.com/job/businessplatform/lastSuccessfulBuild"
    local api_url="$jenkins_url/api/xml"

    ensure_directory "$base_dir"
    ensure_wget
    ensure_curl
    doesjavaexist
    ensure_java21

    cd "$base_dir" || { echo "Failed to change directory to $base_dir"; exit 1; }

    echo "Fetching build information..."
    local api_xml
    api_xml=$(fetch_build_info "$username" "$password" "$api_url")

    if ! echo "$api_xml" | grep -q "<id>"; then
        echo "Failed to fetch build information from Jenkins."
        exit 1
    fi

    local build_id
    local artifact_fileName
    build_id=$(extract_from_xml "$api_xml" "id")
    artifact_fileName=$(extract_from_xml "$api_xml" "fileName")

    if [ ! -f "bm-$build_id.jar" ]; then
        echo "Downloading artifact: $artifact_fileName"
        download_artifact "$jenkins_url/artifact/target/$artifact_fileName" "bm-$build_id.jar"
        if [ $? -ne 0 ]; then
            echo "Failed to download artifact."
            rm -f "bm-$build_id.jar" # Remove corrupted file, if any
            echo "Retrying script execution..."
            exec "/home/ec2-user/start.sh"
        fi
    fi

    trap "echo 'Script interrupted by user. Exiting gracefully.'; exit 130" SIGINT

    echo "Running build bm-$build_id.jar..."
    java -jar "bm-$build_id.jar" -pr

    if [ $? -ne 0 ]; then
        echo "Failed to run the JAR file. Assuming the JAR file is corrupted."
        rm -f "bm-$build_id.jar"
        echo "Retrying script execution..."
        exec "/home/ec2-user/start.sh"
    fi

    echo "Script executed successfully."
}

# Ensure not root
if [ "$(id -u)" -eq 0 ]; then
    echo "This script should NOT be ran as root."
    exit 1
fi
# Run main logic
main
