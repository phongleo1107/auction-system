package com.team.auction.network.protocol;

public class Main {
    public static void main(String[] args){
        String credentials = "username: password";
        String user = "User1 (id = 3618, name: SonaldoRex)";

        Request request = new Request("LOGIN", credentials);
        System.out.println("Request: " + request);

        Response response = new Response(true, "Thành công", user);
        System.out.println("Response: " + response);
    }
    
}
