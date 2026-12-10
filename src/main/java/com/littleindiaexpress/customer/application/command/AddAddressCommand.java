package com.littleindiaexpress.customer.application.command;

public record AddAddressCommand(String line1, String line2, String city, String region, String postalCode) {
}
