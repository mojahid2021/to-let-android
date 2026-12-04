package com.mojahid.to_let.data.remote.dto;

public class DeleteAccountRequest {
    private final String password;

    public DeleteAccountRequest(String password) {
        this.password = password;
    }
}
