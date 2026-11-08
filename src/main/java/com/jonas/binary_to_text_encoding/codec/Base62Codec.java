package com.jonas.binary_to_text_encoding.codec;

/**
 * Hand-written Base62 (B62-1 to B62-7). The input is read as one big unsigned number and converted by
 * repeated division by 62 on the byte array itself, without a big-number library.
 */
public class Base62Codec implements BinaryTextCodec {

	private static final String ALPHABET =
			"0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

	private static final int[] VALUES = new int[256];

	static {
		java.util.Arrays.fill(VALUES, -1);
		for (int v = 0; v < ALPHABET.length(); v++) {
			VALUES[ALPHABET.charAt(v)] = v;
		}
	}

	@Override
	public String encode(byte[] data) {
		int zeros = 0;
		while (zeros < data.length && data[zeros] == 0) {
			zeros++;
		}

		// B62-4: each pass divides the number by 62 in place and yields one remainder
		byte[] number = java.util.Arrays.copyOfRange(data, zeros, data.length);
		StringBuilder digits = new StringBuilder();
		int start = 0;
		while (start < number.length) {
			int remainder = 0;
			for (int i = start; i < number.length; i++) {
				int current = remainder * 256 + (number[i] & 0xFF);
				number[i] = (byte) (current / 62);
				remainder = current % 62;
			}
			digits.append(ALPHABET.charAt(remainder));
			while (start < number.length && number[start] == 0) {
				start++;
			}
		}

		// B62-3, B62-5: the last remainder comes first; leading zero bytes become leading '0'
		StringBuilder out = new StringBuilder(zeros + digits.length());
		out.append("0".repeat(zeros));
		return out.append(digits.reverse()).toString();
	}

	@Override
	public byte[] decode(String text) {
		int[] values = new int[text.length()];
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			int value = c < VALUES.length ? VALUES[c] : -1;
			if (value < 0) {
				throw new InvalidEncodingException("Invalid character '" + c + "' at position " + (i + 1));
			}
			values[i] = value;
		}

		int zeros = 0;
		while (zeros < values.length && values[zeros] == 0) {
			zeros++;
		}

		// B62-6: fold the remaining characters in with multiply-by-62-and-add, least significant byte first
		byte[] little = new byte[(values.length - zeros) * 3 / 4 + 1];
		int length = 0;
		for (int i = zeros; i < values.length; i++) {
			int carry = values[i];
			for (int j = 0; j < length; j++) {
				int current = (little[j] & 0xFF) * 62 + carry;
				little[j] = (byte) current;
				carry = current >>> 8;
			}
			while (carry > 0) {
				little[length++] = (byte) carry;
				carry >>>= 8;
			}
		}

		byte[] out = new byte[zeros + length];
		for (int i = 0; i < length; i++) {
			out[zeros + i] = little[length - 1 - i];
		}
		return out;
	}
}
