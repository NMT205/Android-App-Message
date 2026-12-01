package com.example.appBTL.listener;

import com.example.appBTL.model.Group;
import com.example.appBTL.model.User;

public interface ConversionListener {
    void onConversionClicked(User user);
    void onGroupClicked(Group group);
}
