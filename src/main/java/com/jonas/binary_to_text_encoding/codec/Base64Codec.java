package com.jonas.binary_to_text_encoding.codec;

import java.nio.charset.StandardCharsets;

/**
 * Hand-written Base64 following RFC 4648 section 4 (ALG-1).
 */
public class Base64Codec implements BinaryTextCodec {

	private static final String ALPHABET =
			"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";

	private static final char PAD = '=';

	private static final int[] VALUES = new int[256];

	static {
		java.util.Arrays.fill(VALUES, -1);
		for (int v = 0; v < ALPHABET.length(); v++) {
			VALUES[ALPHABET.charAt(v)] = v;
		}
	}

	@Override
	public String encode(byte[] data) {
		StringBuilder out = new StringBuilder(Math.ceilDiv(data.length, 3) * 4);
		int i = 0;
		for (; i + 3 <= data.length; i += 3) {
			int group = (data[i] & 0xFF) << 16 | (data[i + 1] & 0xFF) << 8 | (data[i + 2] & 0xFF);
			out.append(ALPHABET.charAt(group >> 18 & 0x3F))
					.append(ALPHABET.charAt(group >> 12 & 0x3F))
					.append(ALPHABET.charAt(group >> 6 & 0x3F))
					.append(ALPHABET.charAt(group & 0x3F));
		}
		int left = data.length - i;
		if (left == 1) {
			int group = (data[i] & 0xFF) << 16;
			out.append(ALPHABET.charAt(group >> 18 & 0x3F))
					.append(ALPHABET.charAt(group >> 12 & 0x3F))
					.append(PAD).append(PAD);
		}
		else if (left == 2) {
			int group = (data[i] & 0xFF) << 16 | (data[i + 1] & 0xFF) << 8;
			out.append(ALPHABET.charAt(group >> 18 & 0x3F))
					.append(ALPHABET.charAt(group >> 12 & 0x3F))
					.append(ALPHABET.charAt(group >> 6 & 0x3F))
					.append(PAD);
		}
		return out.toString();
	}

	@Override
	public byte[] decode(String text) {
		String clean = removeWhitespace(text);

		int bodyLength = clean.length();
		while (bodyLength > 0 && clean.charAt(bodyLength - 1) == PAD) {
			bodyLength--;
		}
		int padding = clean.length() - bodyLength;
		if (padding > 2) {
			throw new InvalidEncodingException("Too much padding: at most two '=' are allowed");
		}

		int[] sextets = new int[bodyLength];
		for (int i = 0; i < bodyLength; i++) {
			char c = clean.charAt(i);
			if (c == PAD) {
				throw new InvalidEncodingException("Padding '=' is in the wrong place (position " + (i + 1) + ")");
			}
			int value = c < VALUES.length ? VALUES[c] : -1;
			if (value < 0) {
				throw new InvalidEncodingException("Invalid character '" + c + "' at position " + (i + 1));
			}
			sextets[i] = value;
		}

		int rest = bodyLength % 4;
		if (padding > 0 && clean.length() % 4 != 0) {
			throw new InvalidEncodingException("Incomplete padding: with '=' the length must be a multiple of 4");
		}
		if (rest == 1) {
			throw new InvalidEncodingException("Invalid length: one leftover character cannot form a byte");
		}

		int fullGroups = bodyLength / 4;
		byte[] out = new byte[fullGroups * 3 + (rest == 0 ? 0 : rest - 1)];
		int o = 0;
		int s = 0;
		for (int g = 0; g < fullGroups; g++, s += 4) {
			int group = sextets[s] << 18 | sextets[s + 1] << 12 | sextets[s + 2] << 6 | sextets[s + 3];
			out[o++] = (byte) (group >> 16);
			out[o++] = (byte) (group >> 8);
			out[o++] = (byte) group;
		}
		if (rest == 2) {
			if ((sextets[s + 1] & 0x0F) != 0) {
				throw new InvalidEncodingException("Unused trailing bits are not zero");
			}
			out[o] = (byte) (sextets[s] << 2 | sextets[s + 1] >> 4);
		}
		else if (rest == 3) {
			if ((sextets[s + 2] & 0x03) != 0) {
				throw new InvalidEncodingException("Unused trailing bits are not zero");
			}
			int group = sextets[s] << 10 | sextets[s + 1] << 4 | sextets[s + 2] >> 2;
			out[o++] = (byte) (group >> 8);
			out[o] = (byte) group;
		}
		return out;
	}

	private static String removeWhitespace(String text) {
		StringBuilder sb = new StringBuilder(text.length());
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c != ' ' && c != '\t' && c != '\r' && c != '\n') {
				sb.append(c);
			}
		}
		return sb.toString();
	}

//	static void main() {
//		Base64Codec base64Codec = new Base64Codec();
//		base64Codec.encode("////".getBytes(StandardCharsets.UTF_8));
//	}

//	static void main() {
//		byte b = -100;
//		int i = b & 0xFF;
//		String negativeBinaryString = Integer.toBinaryString(i);
//		System.out.println(negativeBinaryString);
//		"ç".getBytes(StandardCharsets.UTF_8);
//	}
}
