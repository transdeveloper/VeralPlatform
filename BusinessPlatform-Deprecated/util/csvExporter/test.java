//name,recipientEmail,paymentReference,receiverType,amountCurrency,amount,sourceCurrency,targetCurrency,IBAN
//TheFinnaCompany Ltd,e.g. example@example.ex (optional),Invoice 1,INSTITUTION,target,1000,GBP,TRY,TR330006100519786457841326
//name,recipientEmail,paymentReference,receiverType,amountCurrency,amount,sourceCurrency,targetCurrency,IBAN
//Test User,,REF123456,INDIVIDUAL,target,1000,GBP,TRY,TR330006100519786457841326
//Test User,,REF123456,INDIVIDUAL,TRY,100.0,GBP,GBP,TR330006100519786457841326
//Test User,,REF123456,INDIVIDUAL,TRY,100.0,GBP,GBP,DE89370400440532013000
//Test User,,REF123456,INDIVIDUAL,TRY,100.0,GBP,GBP,NL91ABNA0417164300
//Test User,,REF123456,INDIVIDUAL,TRY,100.0,GBP,GBP,GB29NWBK60161331926819
//Test User,,REF123456,INDIVIDUAL,TRY,100.0,GBP,GBP,IL620108000000099999999

//class IBAN
interface IBANInterface {
	String getIBAN();

	void setIBAN(String iban);

	// country
	String getCountry();

	// verify
	boolean verify();
}

// main
public class test {
	public static void main(String[] args) {

	}


}

class IBAN implements IBANInterface {
	private String iban;
	private String country;

	public IBAN(String iban, String country) {
		this.iban = iban;
		this.country = country;
	}

	@Override
	public String getIBAN() {
		return iban;
	}

	@Override
	public void setIBAN(String iban) {
		this.iban = iban;
	}

	@Override
	public String getCountry() {
		return country;
	}

	@Override
	public boolean verify() {
		// Implement verification logic here
		return true; // Placeholder for actual verification logic
	}
}

// every country has a different IBAN format
// UK uses MOD10, MOD11, DBLAL
class UKIBAN extends IBAN {
	public UKIBAN(String iban) {
		super(iban, "GB");
	}

	@Override
	public boolean verify() {
		// Implement UK-specific verification logic here
		return true; // Placeholder for actual verification logic
	}
}