package com.prashanth.order_fulfillment.activity;

public class OrderActivityImpl implements OrderActivity {
    @Override
    public void createOrder(String orderId) {
        System.out.println("Creating Order : " + orderId);
    }
}
