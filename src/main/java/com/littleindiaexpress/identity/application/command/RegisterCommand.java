package com.littleindiaexpress.identity.application.command;

public record RegisterCommand(String fullName, String email, String phone, String password) {
}
