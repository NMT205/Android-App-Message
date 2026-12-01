package com.example.appBTL.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.appBTL.R;
import com.example.appBTL.adapter.SelectUserAdapter;
import com.example.appBTL.model.Group;
import com.example.appBTL.model.User;
import com.example.appBTL.utility.Constants;
import com.example.appBTL.utility.PreferenceManager;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Chọn thành viên + đặt tên để tạo nhóm nhắn tin mới. */
public class CreateGroupActivity extends BaseActivity {
    private static final int MIN_OTHER_MEMBERS = 2; // nhóm tối thiểu 3 người (tính cả người tạo)

    private EditText inputGroupName, inputSearchMember;
    private TextView txtSelectedCount;
    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private Button btnCreate;

    private PreferenceManager preferenceManager;
    private FirebaseFirestore database;
    private final List<User> allUsers = new ArrayList<>();
    private final Set<String> selectedIds = new HashSet<>();
    private SelectUserAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_create_group);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        preferenceManager = new PreferenceManager(getApplicationContext());
        database = FirebaseFirestore.getInstance();

        inputGroupName = findViewById(R.id.inputGroupName);
        inputSearchMember = findViewById(R.id.inputSearchMember);
        txtSelectedCount = findViewById(R.id.txtSelectedCount);
        recyclerView = findViewById(R.id.memberRecyclerView);
        progressBar = findViewById(R.id.progressBarGroup);
        btnCreate = findViewById(R.id.btnCreateGroup);

        adapter = new SelectUserAdapter(new ArrayList<>(), selectedIds,
                count -> txtSelectedCount.setText("Đã chọn: " + count));
        recyclerView.setAdapter(adapter);

        findViewById(R.id.btnBackGroup).setOnClickListener(v -> onBackPressed());
        btnCreate.setOnClickListener(v -> createGroup());
        inputSearchMember.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { filter(s.toString()); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        loadUsers();
    }

    private void loadUsers() {
        String me = preferenceManager.getString(Constants.KEY_USER_ID);
        database.collection(Constants.KEY_COLLECTION_USERS).get().addOnCompleteListener(task -> {
            progressBar.setVisibility(View.GONE);
            if (task.isSuccessful() && task.getResult() != null) {
                allUsers.clear();
                for (QueryDocumentSnapshot doc : task.getResult()) {
                    if (doc.getId().equals(me)) continue;
                    User u = new User();
                    u.id = doc.getId();
                    u.name = doc.getString(Constants.KEY_NAME);
                    u.email = doc.getString(Constants.KEY_EMAIL);
                    u.image = doc.getString(Constants.KEY_IMAGE);
                    u.phone = doc.getString(Constants.KEY_PHONE);
                    u.date = doc.getString(Constants.KEY_DATE);
                    allUsers.add(u);
                }
                adapter.updateList(new ArrayList<>(allUsers));
                recyclerView.setVisibility(View.VISIBLE);
            } else {
                Toast.makeText(this, "Không tải được danh sách người dùng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void filter(String text) {
        String key = text.trim().toLowerCase();
        List<User> filtered = new ArrayList<>();
        for (User u : allUsers) {
            String name = u.name != null ? u.name.toLowerCase() : "";
            String email = u.email != null ? u.email.toLowerCase() : "";
            if (key.isEmpty() || name.contains(key) || email.contains(key)) filtered.add(u);
        }
        adapter.updateList(filtered);
    }

    private void createGroup() {
        String name = inputGroupName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập tên nhóm", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedIds.size() < MIN_OTHER_MEMBERS) {
            Toast.makeText(this, "Chọn ít nhất " + MIN_OTHER_MEMBERS + " thành viên", Toast.LENGTH_SHORT).show();
            return;
        }
        String me = preferenceManager.getString(Constants.KEY_USER_ID);
        List<String> members = new ArrayList<>();
        members.add(me);
        members.addAll(selectedIds);

        HashMap<String, Object> data = new HashMap<>();
        data.put(Constants.KEY_GROUP_NAME, name);
        data.put(Constants.KEY_CREATED_BY, me);
        data.put(Constants.KEY_MEMBERS, members);
        data.put(Constants.KEY_LAST_MESSAGE, "Nhóm đã được tạo");
        data.put(Constants.KEY_LAST_SENDER_NAME, "");
        data.put(Constants.KEY_TIMESTAMP, new Date());

        btnCreate.setEnabled(false);
        database.collection(Constants.KEY_COLLECTION_GROUPS).add(data)
                .addOnSuccessListener(ref -> {
                    Group g = new Group();
                    g.id = ref.getId();
                    g.name = name;
                    g.createdBy = me;
                    g.members = members;
                    Intent intent = new Intent(this, GroupChatActivity.class);
                    intent.putExtra(Constants.KEY_GROUP, g);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnCreate.setEnabled(true);
                    Toast.makeText(this, "Tạo nhóm thất bại", Toast.LENGTH_SHORT).show();
                });
    }
}
