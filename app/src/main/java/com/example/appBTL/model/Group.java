package com.example.appBTL.model;

import com.example.appBTL.utility.Constants;
import com.google.firebase.firestore.DocumentSnapshot;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Group implements Serializable {
    public String id, name, image, createdBy;
    public List<String> members = new ArrayList<>();

    @SuppressWarnings("unchecked")
    public static Group fromSnapshot(DocumentSnapshot doc) {
        Group g = new Group();
        g.id = doc.getId();
        g.name = doc.getString(Constants.KEY_GROUP_NAME);
        g.image = doc.getString(Constants.KEY_IMAGE);
        g.createdBy = doc.getString(Constants.KEY_CREATED_BY);
        Object m = doc.get(Constants.KEY_MEMBERS);
        if (m instanceof List) {
            g.members = new ArrayList<>((List<String>) m);
        }
        return g;
    }
}
