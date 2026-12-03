package com.mojahid.to_let;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.dto.ApiError;

import org.junit.Test;

public class ApiErrorParserTest {

    private final ApiErrorParser parser = new ApiErrorParser(new Gson());

    @Test
    public void parseJson_loginRequiresVerification403() {
        String json = "{"
                + "\"statusCode\": 403,"
                + "\"error\": \"Error\","
                + "\"message\": \"Phone number is not verified. Enter the verification code sent to your phone.\","
                + "\"requiresVerification\": true,"
                + "\"phone\": \"+15551234567\""
                + "}";

        ApiError error = parser.parseJson(json, 403);
        assertNotNull(error);
        assertEquals(403, error.getStatusCode());
        assertTrue(error.isRequiresVerification());
        assertEquals("+15551234567", error.getPhone());
        assertEquals("Phone number is not verified. Enter the verification code sent to your phone.", error.getMessage());
    }

    @Test
    public void parseJson_deactivatedAccount403() {
        String json = "{"
                + "\"statusCode\": 403,"
                + "\"error\": \"Error\","
                + "\"message\": \"Account is deactivated. Please contact support.\""
                + "}";

        ApiError error = parser.parseJson(json, 403);
        assertNotNull(error);
        assertEquals(403, error.getStatusCode());
        assertFalse(error.isRequiresVerification());
        assertEquals("Account is deactivated. Please contact support.", error.getMessage());
    }

    @Test
    public void parseJson_cooldown429() {
        String json = "{"
                + "\"statusCode\": 429,"
                + "\"error\": \"Too Many Requests\","
                + "\"message\": \"Please wait 54 seconds before requesting a new code.\""
                + "}";

        ApiError error = parser.parseJson(json, 429);
        assertNotNull(error);
        assertEquals(429, error.getStatusCode());
        assertEquals("Please wait 54 seconds before requesting a new code.", error.getMessage());
    }
}
