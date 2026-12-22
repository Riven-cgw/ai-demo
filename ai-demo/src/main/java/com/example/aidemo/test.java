package com.example.aidemo;

import com.example.aidemo.demos.web.User;

import java.util.ArrayList;

public class test {
    public static void main(String[] args) {
        User user = new User();
        user.setName("1.01");
        User user1 = new User();
        user1.setName("1.02");
        User user2 = new User();
        user2.setName("1");
        User user3 = new User();
        user3.setName("0");
        ArrayList<User> list = new ArrayList<>();
        list.add(user);
        list.add(user1);
        list.add(user2);
        list.add(user3);
        list.forEach(itea->{
            String[] split = itea.getName().split("\\.");
                    for (String s : split) {
                        System.out.println(s);
                    }
        }

        );
    }
}
