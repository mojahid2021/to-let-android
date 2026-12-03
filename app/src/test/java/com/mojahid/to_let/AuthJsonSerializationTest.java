package com.mojahid.to_let;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.mojahid.to_let.data.remote.dto.AuthResponse;
import com.mojahid.to_let.data.remote.dto.MeResponse;
import com.mojahid.to_let.data.remote.dto.RegisterResponse;

import org.junit.Test;

public class AuthJsonSerializationTest {

    private final Gson gson = new Gson();

    @Test
    public void deserializeAuthResponse_mapsTokenAndUser() {
        String json = "{"
                + "\"token\": \"eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.payload.sig\","
                + "\"user\": {"
                + "  \"id\": \"cmwfh8v3o0000abc123456789\","
                + "  \"email\": \"sarah.connor@example.com\","
                + "  \"firstName\": \"Sarah\","
                + "  \"lastName\": \"Connor\","
                + "  \"phone\": \"+15551234567\","
                + "  \"isActive\": true,"
                + "  \"isVerified\": true,"
                + "  \"role\": \"USER\","
                + "  \"createdAt\": \"2026-11-14T10:00:00.000Z\""
                + "}"
                + "}";

        AuthResponse response = gson.fromJson(json, AuthResponse.class);
        assertNotNull(response);
        assertEquals("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.payload.sig", response.getToken());
        assertNotNull(response.getUser());
        assertEquals("Sarah Connor", response.getUser().getFullName());
        assertEquals("SC", response.getUser().getInitials());
        assertTrue(response.getUser().isVerified());
        assertEquals("USER", response.getUser().getRole());
    }

    @Test
    public void deserializeRegisterResponse_mapsFields() {
        String json = "{"
                + "\"message\": \"Registration successful. An SMS verification code has been sent to your phone.\","
                + "\"userId\": \"cmwfh8v3o0000abc123456789\","
                + "\"phone\": \"+15551234567\","
                + "\"isVerified\": false"
                + "}";

        RegisterResponse response = gson.fromJson(json, RegisterResponse.class);
        assertNotNull(response);
        assertFalse(response.isVerified());
        assertEquals("+15551234567", response.getPhone());
        assertEquals("cmwfh8v3o0000abc123456789", response.getUserId());
    }

    @Test
    public void deserializeMeResponse_mapsPermissions() {
        String json = "{"
                + "\"id\": \"cmwfh8v3o0000abc123456789\","
                + "\"email\": \"sarah.connor@example.com\","
                + "\"firstName\": \"Sarah\","
                + "  \"lastName\": \"Connor\","
                + "\"phone\": \"+15551234567\","
                + "\"isActive\": true,"
                + "\"isVerified\": true,"
                + "\"role\": \"USER\","
                + "\"permissions\": [\"auth.profile.view\", \"auth.session.delete\"],"
                + "\"createdAt\": \"2026-11-14T10:00:00.000Z\""
                + "}";

        MeResponse response = gson.fromJson(json, MeResponse.class);
        assertNotNull(response);
        assertEquals(2, response.getPermissions().size());
        assertEquals("auth.profile.view", response.getPermissions().get(0));
    }
}
