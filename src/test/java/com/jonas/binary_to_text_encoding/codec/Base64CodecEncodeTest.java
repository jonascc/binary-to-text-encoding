package com.jonas.binary_to_text_encoding.codec;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Base64CodecEncodeTest {

	private final Base64Codec codec = new Base64Codec();

	// ALG-2, ALG-3, ALG-4: RFC 4648 section 10 vectors, plus the UTF-8 case
	@ParameterizedTest(name = "\"{0}\" -> \"{1}\"")
	@CsvSource(value = {
			"'',''",
			"f,Zg==",
			"fo,Zm8=",
			"foo,Zm9v",
			"foob,Zm9vYg==",
			"fooba,Zm9vYmE=",
			"foobar,Zm9vYmFy",
			"café,Y2Fmw6k=",
			"Man,TWFu"
	})
	void encodesTextVectors(String input, String expected) {
		assertEquals(expected, codec.encode(input.getBytes(StandardCharsets.UTF_8)));
	}

	// Signed-byte pitfall: each byte needs & 0xFF
	@Test
	void encodesAllOnesAsSlashes() {
		assertEquals("////", codec.encode(new byte[] {(byte) 0xFF, (byte) 0xFF, (byte) 0xFF}));
	}

	@Test
	void encodesPlusCase() {
		assertEquals("++++", codec.encode(new byte[] {(byte) 0xFB, (byte) 0xEF, (byte) 0xBE}));
	}

	// Negative byte after bytes that are not all ones: without & 0xFF, sign extension
	// would set bits 8-31 and overwrite the earlier bytes
	@Test
	void encodesNegativeByteAfterZeroBytes() {
		assertEquals("AAD/", codec.encode(new byte[] {0x00, 0x00, (byte) 0xFF}));
	}

	@Test
	void outputLengthIsFourTimesCeilOfThirds() {
		for (int n = 0; n <= 20; n++) {
			assertEquals(4 * ((n + 2) / 3), codec.encode(new byte[n]).length());
		}
	}
}
