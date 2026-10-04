package com.jonas.binary_to_text_encoding.codec;

/**
 * Thrown when text cannot be decoded. The message is plain text meant to be shown to the user (ERR-9).
 */
public class InvalidEncodingException extends RuntimeException {

	public InvalidEncodingException(String message) {
		super(message);
	}
}
