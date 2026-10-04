package com.jonas.binary_to_text_encoding.codec;

import java.nio.charset.StandardCharsets;

/**
 * Hand-written Base64 following RFC 4648 section 4 (ALG-1).
 */
public class Base64Codec implements BinaryTextCodec {

	private static final String ALPHABET =
			"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";

	private static final char PAD = '=';

	@Override
	public String encode(byte[] data) {
		StringBuilder out = new StringBuilder((data.length + 2) / 3 * 4);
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
		throw new UnsupportedOperationException("Base64 decoding is implemented in Step 3");
	}

	static void main() {
		Base64Codec base64Codec = new Base64Codec();
		base64Codec.encode("////".getBytes(StandardCharsets.UTF_8));
	}
}
