/*
 * Copyright © 2025 TheFinnaCompany Ltd. All rights reserved.
 * This file is proprietary and confidential. By accessing, using, or modifying this file, you agree to the following:
 * 1. All intellectual property rights are owned exclusively by TheFinnaCompany Ltd.
 * 2. This file is intended solely for internal use within TheFinnaCompany Ltd.
 *    Unauthorized distribution, modification, or external use is strictly prohibited.
 * 3. All contributions (code, documentation, etc.) become the sole property of TheFinnaCompany Ltd.
 * 4. Internal confidentiality and non-disclosure agreements fully apply to this file.
 * 5. Any unauthorized use or disclosure may result in legal consequences.
 * For questions or policy clarifications, contact: engineering@finnacloud.com
 */

package com.finnacorp.financial;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

public class ExchangeRateFetcher {

	public static Map<String, Double> getExchangeRates(String xmlUrl) throws Exception {
		Map<String, Double> rates = new HashMap<>();

		DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
		DocumentBuilder builder = factory.newDocumentBuilder();
		Document doc = builder.parse(new URL(xmlUrl).openStream());
		doc.getDocumentElement().normalize();

		NodeList currencyList = doc.getElementsByTagName("Currency");

		for (int i = 0; i < currencyList.getLength(); i++) {
			Element currency = (Element) currencyList.item(i);
			String code = currency.getAttribute("CurrencyCode");

			String forexBuyingStr = getTag(currency, "ForexBuying");
			String forexSellingStr = getTag(currency, "ForexSelling");

			if (!forexBuyingStr.isEmpty() && !forexSellingStr.isEmpty()) {
				double forexBuying = Double.parseDouble(forexBuyingStr);
				double forexSelling = Double.parseDouble(forexSellingStr);

				// From TRY to currency (how much currency per 1 TRY)
				rates.put("TRY/" + code, 1.0 / forexSelling);

				// From currency to TRY (how much TRY per 1 currency)
				rates.put(code + "/TRY", forexBuying);
			}
		}

		return rates;
	}

	private static String getTag(Element parent, String tag) {
		NodeList list = parent.getElementsByTagName(tag);
		if (list.getLength() > 0) {
			return list.item(0).getTextContent().trim();
		}
		return "";
	}
}