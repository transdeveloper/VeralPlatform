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

#!/bin/bash
yum update -q -y

ensure_curl
ensure_wget

curl https://finnacorp.s3.il-central-1.amazonaws.com/ec2deployment.sh -o /home/ec2-user/start.sh
chmod +x /home/ec2-user/start.sh

# echo systemd service file
echo "[Unit]
      Description=Business Manager
      After=network.target
      StartLimitIntervalSec=0

      [Service]
      Type=simple
      Restart=always
      RestartSec=1
      User=ec2-user
      ExecStart=/usr/bin/bash /home/ec2-user/start.sh

      [Install]
      WantedBy=multi-user.target" > /etc/systemd/system/bm.service

systemctl daemon-reload
systemctl enable bm.service
systemctl start bm.service