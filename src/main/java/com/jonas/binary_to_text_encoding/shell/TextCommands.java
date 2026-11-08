package com.jonas.binary_to_text_encoding.shell;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

import com.jonas.binary_to_text_encoding.codec.Base64Codec;
import com.jonas.binary_to_text_encoding.codec.BinaryTextCodec;
import com.jonas.binary_to_text_encoding.codec.InvalidEncodingException;

import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.Option;
import org.springframework.stereotype.Component;

/**
 * Shell commands that encode and decode text (TXT-1 to TXT-6). Failures become plain messages (ERR-9).
 */
@Component
public class TextCommands {

	private final BinaryTextCodec codec = new Base64Codec();

	@Command(name = "encode-text", description = "Encode text (UTF-8) as Base64")
	public String encodeText(
			@Option(longName = "text", shortName = 't', description = "The text to encode", required = true) String text) {
		try {
			return "Encoded:\n" + codec.encode(text.getBytes(StandardCharsets.UTF_8));
		}
		catch (RuntimeException e) {
			return unexpected(e);
		}
	}

	@Command(name = "decode-text", description = "Decode a Base64 string to text (UTF-8)")
	public String decodeText(
			@Option(longName = "text", shortName = 't', description = "The Base64 string to decode", required = true) String text) {
		try {
			byte[] bytes = codec.decode(text);
			return "Decoded:\n" + StandardCharsets.UTF_8.newDecoder()
					.onMalformedInput(CodingErrorAction.REPORT)
					.onUnmappableCharacter(CodingErrorAction.REPORT)
					.decode(ByteBuffer.wrap(bytes));
		}
		catch (CharacterCodingException e) {
			return "Error: the decoded data is not text (it is not valid UTF-8). Use decode-file instead.";
		}
		catch (InvalidEncodingException e) {
			return "Error: " + e.getMessage();
		}
		catch (RuntimeException e) {
			return unexpected(e);
		}
	}

	private static String unexpected(RuntimeException e) {
		return "Error: something went wrong (" + e.getMessage() + ")";
	}
}
