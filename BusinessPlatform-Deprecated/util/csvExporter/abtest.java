/*
 * Copyright (c) 2025 TheFinnaCompany Ltd. All rights reserved.
 *
 * By accessing, using, or modifying this file, you acknowledge and agree that:
 * 1. All intellectual property rights, including copyright, are owned by TheFinnaCompany Ltd.
 * 2. This file is intended for internal use only within TheFinnaCompany Ltd, and any unauthorized use, distribution, or modification is prohibited.
 * 3. Any contributions made to this file, whether through code, documentation, or other content, are considered the exclusive property of TheFinnaCompany Ltd.
 * 4. Internal agreements, including confidentiality and non-disclosure obligations, apply to all use of this file.
 * 5. Unauthorized disclosure or use of this file outside of TheFinnaCompany Ltd may result in legal consequences.
 *
 * For inquiries or clarifications, please refer to the internal policies or contact corp@finnacloud.net
 */

interface IBANInterface {
	String getIBAN();

	void setIBAN(String iban);

	String getCountry();

	boolean verify();
}

public class TestIBAN {
	public static void main(String[] args) {
		IBAN[] ibans = {
						new TurkeyIBAN("TR330006100519786457841326"),
						new GermanyIBAN("DE89370400440532013000"),
						new NetherlandsIBAN("NL91ABNA0417164300"),
						new UKIBAN("GB82WEST12345698765432")
		};

		for (IBAN iban : ibans) {
			System.out.printf("IBAN: %s | Country: %s | Valid: %b%n",
							iban.getIBAN(), iban.getCountry(), iban.verify());
		}
	}
}

class IBAN implements IBANInterface {
	protected String iban;
	protected String country;

	public IBAN(String iban, String country) {
		this.iban = iban.replaceAll("\\s+", "").toUpperCase();
		this.country = country;
	}

	@Override
	public String getIBAN() {
		return iban;
	}

	@Override
	public void setIBAN(String iban) {
		this.iban = iban.replaceAll("\\s+", "").toUpperCase();
	}

	@Override
	public String getCountry() {
		return country;
	}

	@Override
	public boolean verify() {
		return verifyLength() && verifyBasicIBAN(iban);
	}

	protected boolean verifyLength() {
		// Default check: length between 15 and 34
		int len = iban.length();
		return len >= 15 && len <= 34;
	}

	protected boolean verifyBasicIBAN(String iban) {
		if (iban.length() < 15 || iban.length() > 34) {
			return false;
		}
		String rearranged = iban.substring(4) + iban.substring(0, 4);

		StringBuilder numericIBAN = new StringBuilder();
		for (char ch : rearranged.toCharArray()) {
			if (Character.isDigit(ch)) {
				numericIBAN.append(ch);
			} else if (Character.isLetter(ch)) {
				numericIBAN.append(ch - 'A' + 10);
			} else {
				return false;
			}
		}

		String numStr = numericIBAN.toString();
		int mod = 0;
		for (int i = 0; i < numStr.length(); i += 7) {
			String part = (mod == 0 ? "" : Integer.toString(mod)) + numStr.substring(i, Math.min(i + 7, numStr.length()));
			mod = Integer.parseInt(part) % 97;
		}
		return mod == 1;
	}
}

class TurkeyIBAN extends IBAN {
	public TurkeyIBAN(String iban) {
		super(iban, "TR");
	}

	@Override
	protected boolean verifyLength() {
		return iban.length() == 26;  // Turkey IBAN is always 26 chars
	}

	@Override
	public boolean verify() {
		return verifyLength() && verifyBasicIBAN(iban);
		// You can add Turkey-specific bank code checks here if needed
	}
}

class GermanyIBAN extends IBAN {
	public GermanyIBAN(String iban) {
		super(iban, "DE");
	}

	@Override
	protected boolean verifyLength() {
		return iban.length() == 22;  // Germany IBAN length fixed at 22
	}

	@Override
	public boolean verify() {
		return verifyLength() && verifyBasicIBAN(iban);
		// Germany-specific checks can be added here if needed
	}
}

class NetherlandsIBAN extends IBAN {
	public NetherlandsIBAN(String iban) {
		super(iban, "NL");
	}

	@Override
	protected boolean verifyLength() {
		return iban.length() == 18; // Netherlands IBAN length fixed at 18
	}

	@Override
	public boolean verify() {
		return verifyLength() && verifyBasicIBAN(iban);
		// Netherlands-specific checks can be added here
	}
}

class UKIBAN extends IBAN {
	public UKIBAN(String iban) {
		super(iban, "GB");
	}

	@Override
	protected boolean verifyLength() {
		return iban.length() == 22;
	}

	@Override
	public boolean verify() {
		return verifyLength() && verifyBasicIBAN(iban);
	}
}