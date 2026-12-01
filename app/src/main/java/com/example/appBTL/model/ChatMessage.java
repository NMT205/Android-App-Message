package com.example.appBTL.model;

import java.util.Date;

public class ChatMessage {
    public String senderId, receiverId, message, dateTime;
    public String image;
    public Date dateObject;
    public String conversionId, conversionName, conversionImg;
    public String conversionPhone, conversionEmail, conversionDate;

    // ----- Nhóm nhắn tin -----
    public boolean isGroup = false;
    public String groupId;
    public String senderName;
    public Group group;
}
