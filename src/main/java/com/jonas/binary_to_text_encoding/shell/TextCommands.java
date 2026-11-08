package com.jonas.binary_to_text_encoding.shell;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

import com.jonas.binary_to_text_encoding.codec.Base62Codec;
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

	private final BinaryTextCodec base64 = new Base64Codec();

	private final BinaryTextCodec base62 = new Base62Codec();

	@Command(name = "encode-text", description = "Encode text (UTF-8) as Base64 or Base62")
	public String encodeText(
			@Option(longName = "text", shortName = 't', description = "The text to encode", required = true) String text,
			@Option(longName = "base", shortName = 'b', description = "The encoding: 64 or 62", defaultValue = "64") String base) {
		try {
			BinaryTextCodec codec = codecFor(base);
			return "Encoded:\n" + codec.encode(text.getBytes(StandardCharsets.UTF_8));
		}
		catch (InvalidEncodingException e) {
			return "Error: " + e.getMessage();
		}
		catch (RuntimeException e) {
			return unexpected(e);
		}
	}

	@Command(name = "decode-text", description = "Decode a Base64 or Base62 string to text (UTF-8)")
	public String decodeText(
			@Option(longName = "text", shortName = 't', description = "The string to decode", required = true) String text,
			@Option(longName = "base", shortName = 'b', description = "The encoding: 64 or 62", defaultValue = "64") String base) {
		try {
			byte[] bytes = codecFor(base).decode(text);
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

	private BinaryTextCodec codecFor(String base) {
		return switch (base == null ? "" : base.trim()) {
			case "64" -> base64;
			case "62" -> base62;
			default -> throw new InvalidEncodingException("Invalid --base '" + base + "': the valid values are 64 and 62");
		};
	}

	private static String unexpected(RuntimeException e) {
		return "Error: something went wrong (" + e.getMessage() + ")";
	}
}
