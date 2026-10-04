package com.jonas.binary_to_text_encoding.codec;

/**
 * Converts bytes to text and back (ALG-6, B62-8). Plain Java: no Spring, console or file code (APP-7).
 */
public interface BinaryTextCodec {

	String encode(byte[] data);

	byte[] decode(String text);
}
