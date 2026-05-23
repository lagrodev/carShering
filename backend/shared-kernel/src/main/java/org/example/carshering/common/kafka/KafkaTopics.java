package org.example.carshering.common.kafka;

public final class KafkaTopics {

    public static final String CONTRACT_EVENTS = "rental.contract.events";
    public static final String PAYMENT_EVENTS  = "payment.events";

    public static final String EMAIL_VERIFIED     = "user.email-verified";
    public static final String CAR_ADDED_FAVORITE = "favorites.car-added";

    private KafkaTopics() {}
}
