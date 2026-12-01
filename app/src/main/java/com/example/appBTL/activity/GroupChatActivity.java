package com.example.appBTL.activity;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.recyclerview.widget.RecyclerView;

import com.example.appBTL.R;
import com.example.appBTL.adapter.ChatAdapter;
import com.example.appBTL.model.ChatMessage;
import com.example.appBTL.model.Group;
import com.example.appBTL.utility.Constants;
import com.example.appBTL.utility.PreferenceManager;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Chat nhóm. Tin nhắn nằm trong collection "chat" cùng với tin 1-1 nhưng có trường
 * groupId (và không có receiverId) nên không lẫn với chat 1-1.
 */
public class GroupChatActivity extends BaseActivity {
    private static final int PICK_IMAGE_REQUEST = 2;

    private TextView txtName;
    private RecyclerView chatView;
    private EditText inputMes;
    private AppCompatImageView btnSend, btnSendImg, imgBack, imgInfo;
    private ProgressBar progressBar;

    private Group group;
    private PreferenceManager preferenceManager;
    private FirebaseFirestore database;
    private ChatAdapter chatAdapter;
    private final List<ChatMessage> chatMessages = new ArrayList<>();
    private final Map<String, String> memberNames = new HashMap<>();
    private final Map<String, Bitmap> memberAvatars = new HashMap<>();
    private String myId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_chat);
        txtName = findViewById(R.id.txtNameUser2);
        imgBack = findViewById(R.id.imgBack1);
        imgInfo = findViewById(R.id.imgInfo);
        chatView = findViewById(R.id.chatRecyclerView);
        inputMes = findViewById(R.id.inputMes);
        btnSend = findViewById(R.id.btnSend);
        btnSendImg = findViewById(R.id.btnSendImg);
        progressBar = findViewById(R.id.progressBar3);

        group = (Group) getIntent().getSerializableExtra(Constants.KEY_GROUP);
        if (group == null) {
            finish();
            return;
        }
        preferenceManager = new PreferenceManager(getApplicationContext());
        database = FirebaseFirestore.getInstance();
        myId = preferenceManager.getString(Constants.KEY_USER_ID);
        txtName.setText(group.name);

        chatAdapter = new ChatAdapter(chatMessages, null, myId);
        chatAdapter.setGroupMode(memberNames, memberAvatars);
        chatView.setAdapter(chatAdapter);

        loadMembers();
        listenGroup();
        listenMessages();

        imgBack.setOnClickListener(v -> onBackPressed());
        imgInfo.setOnClickListener(v -> showGroupInfo());
        btnSend.setOnClickListener(v -> sendText());
        btnSendImg.setOnClickListener(v -> {
            if (!isConnected()) {
                Toast.makeText(this, "không có internet", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            startActivityForResult(intent, PICK_IMAGE_REQUEST);
        });
    }

    // ---------------- thành viên ----------------
    private void loadMembers() {
        memberNames.put(myId, preferenceManager.getString(Constants.KEY_NAME));
        for (String id : new ArrayList<>(group.members)) {
            if (id.equals(myId) || memberNames.containsKey(id)) continue;
            database.collection(Constants.KEY_COLLECTION_USERS).document(id).get()
                    .addOnSuccessListener(doc -> {
                        if (!doc.exists()) return;
                        memberNames.put(id, doc.getString(Constants.KEY_NAME));
                        String img = doc.getString(Constants.KEY_IMAGE);
                        if (img != null) {
                            byte[] bytes = Base64.decode(img, Base64.DEFAULT);
                            memberAvatars.put(id, BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
                        }
                        chatAdapter.notifyDataSetChanged();
                    });
        }
    }

    /** Theo dõi tài liệu nhóm: đổi tên / thêm bớt thành viên / nhóm bị xoá hoặc mình bị loại. */
    private void listenGroup() {
        database.collection(Constants.KEY_COLLECTION_GROUPS).document(group.id)
                .addSnapshotListener(this, (doc, error) -> {
                    if (error != null || doc == null) return;
                    if (!doc.exists()) {
                        // nhóm đã bị xoá (có thể do chính mình là người cuối cùng rời nhóm)
                        if (!isFinishing()) finish();
                        return;
                    }
                    Group latest = Group.fromSnapshot(doc);
                    if (!latest.members.contains(myId)) {
                        if (!isFinishing()) finish();
                        return;
                    }
                    boolean membersChanged = !latest.members.equals(group.members);
                    group = latest;
                    txtName.setText(group.name);
                    if (membersChanged) loadMembers();
                });
    }

    private void showGroupInfo() {
        StringBuilder sb = new StringBuilder();
        for (String id : group.members) {
            String name = memberNames.get(id);
            if (name == null) name = "(đang tải...)";
            if (id.equals(myId)) name += " (bạn)";
            if (id.equals(group.createdBy)) name += " - người tạo";
            sb.append("• ").append(name).append("\n");
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle(group.name + " (" + group.members.size() + " thành viên)")
                .setMessage(sb.toString().trim())
                .setPositiveButton("Đóng", (d, w) -> d.dismiss())
                .setNegativeButton("Rời nhóm", (d, w) -> confirmLeave())
                .show();
    }

    private void confirmLeave() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Xác nhận")
                .setMessage("Bạn có muốn rời nhóm này không?")
                .setPositiveButton("Có", (d, w) -> leaveGroup())
                .setNegativeButton("Không", (d, w) -> d.dismiss())
                .show();
    }

    private void leaveGroup() {
        if (!isConnected()) {
            Toast.makeText(this, "không có internet", Toast.LENGTH_SHORT).show();
            return;
        }
        if (group.members.size() <= 1) {
            // người cuối cùng: xoá luôn nhóm
            database.collection(Constants.KEY_COLLECTION_GROUPS).document(group.id).delete()
                    .addOnSuccessListener(u -> finish());
            return;
        }
        database.collection(Constants.KEY_COLLECTION_GROUPS).document(group.id)
                .update(Constants.KEY_MEMBERS, FieldValue.arrayRemove(myId))
                .addOnSuccessListener(u -> finish())
                .addOnFailureListener(e -> Toast.makeText(this, "Rời nhóm thất bại", Toast.LENGTH_SHORT).show());
    }

    // ---------------- nhận tin ----------------
    private String getReadableDateTime(Date date) {
        return new SimpleDateFormat("MMMM dd, yyyy hh:mm a", Locale.getDefault()).format(date);
    }

    private final EventListener<QuerySnapshot> messageListener = (value, error) -> {
        if (error != null) return;
        if (value != null) {
            for (DocumentChange change : value.getDocumentChanges()) {
                if (change.getType() != DocumentChange.Type.ADDED) continue;
                Date time = change.getDocument().getDate(Constants.KEY_TIMESTAMP);
                if (time == null) time = new Date();
                ChatMessage m = new ChatMessage();
                m.isGroup = true;
                m.groupId = group.id;
                m.senderId = change.getDocument().getString(Constants.KEY_SENDER_ID);
                m.senderName = change.getDocument().getString(Constants.KEY_SENDER_NAME);
                m.message = change.getDocument().getString(Constants.KEY_MESSAGE);
                m.image = change.getDocument().getString(Constants.KEY_IMAGE);
                m.dateObject = time;
                m.dateTime = getReadableDateTime(time);
                chatMessages.add(m);
            }
            Collections.sort(chatMessages, (a, b) -> a.dateObject.compareTo(b.dateObject));
            chatAdapter.notifyDataSetChanged();
            if (!chatMessages.isEmpty()) {
                chatView.scrollToPosition(chatMessages.size() - 1);
            }
            chatView.setVisibility(View.VISIBLE);
        }
        progressBar.setVisibility(View.GONE);
    };

    private void listenMessages() {
        database.collection(Constants.KEY_COLLECTION_CHAT)
                .whereEqualTo(Constants.KEY_GROUP_ID, group.id)
                .addSnapshotListener(this, messageListener);
    }

    // ---------------- gửi tin ----------------
    private HashMap<String, Object> newMessage() {
        HashMap<String, Object> m = new HashMap<>();
        m.put(Constants.KEY_GROUP_ID, group.id);
        m.put(Constants.KEY_SENDER_ID, myId);
        m.put(Constants.KEY_SENDER_NAME, preferenceManager.getString(Constants.KEY_NAME));
        m.put(Constants.KEY_TIMESTAMP, new Date());
        return m;
    }

    private void updateGroupLast(String preview) {
        database.collection(Constants.KEY_COLLECTION_GROUPS).document(group.id).update(
                Constants.KEY_LAST_MESSAGE, preview,
                Constants.KEY_LAST_SENDER_NAME, preferenceManager.getString(Constants.KEY_NAME),
                Constants.KEY_TIMESTAMP, new Date());
    }

    private void sendText() {
        if (!isConnected()) {
            Toast.makeText(this, "không có internet", Toast.LENGTH_SHORT).show();
            return;
        }
        String text = inputMes.getText().toString().trim();
        if (text.isEmpty()) return;
        HashMap<String, Object> m = newMessage();
        m.put(Constants.KEY_MESSAGE, text);
        database.collection(Constants.KEY_COLLECTION_CHAT).add(m);
        updateGroupLast(text);
        inputMes.setText(null);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                Bitmap bitmap = BitmapFactory.decodeStream(in);
                if (bitmap == null) return;
                HashMap<String, Object> m = newMessage();
                m.put(Constants.KEY_IMAGE, encodeImage(bitmap));
                database.collection(Constants.KEY_COLLECTION_CHAT).add(m);
                updateGroupLast("đã gửi 1 ảnh");
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private String encodeImage(Bitmap bitmap) {
        int w = 150;
        int h = bitmap.getHeight() * w / bitmap.getWidth();
        Bitmap preview = Bitmap.createScaledBitmap(bitmap, w, h, false);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        preview.compress(Bitmap.CompressFormat.JPEG, 70, out);
        return Base64.encodeToString(out.toByteArray(), Base64.DEFAULT);
    }

    private boolean isConnected() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo info = cm.getActiveNetworkInfo();
        return info != null && info.isConnected();
    }
}
