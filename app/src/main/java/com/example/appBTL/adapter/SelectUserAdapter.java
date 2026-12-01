package com.example.appBTL.adapter;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.appBTL.databinding.ItemContainerSelectUserBinding;
import com.example.appBTL.model.User;

import java.util.List;
import java.util.Set;

/** Danh sách người dùng có checkbox để chọn thành viên nhóm. */
public class SelectUserAdapter extends RecyclerView.Adapter<SelectUserAdapter.ViewHolder> {
    public interface OnSelectionChanged {
        void onChanged(int selectedCount);
    }

    private List<User> users;
    private final Set<String> selectedIds;
    private final OnSelectionChanged callback;

    public SelectUserAdapter(List<User> users, Set<String> selectedIds, OnSelectionChanged callback) {
        this.users = users;
        this.selectedIds = selectedIds;
        this.callback = callback;
    }

    public void updateList(List<User> newList) {
        users = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemContainerSelectUserBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.setData(users.get(position));
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        final ItemContainerSelectUserBinding binding;

        ViewHolder(ItemContainerSelectUserBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void setData(User user) {
            binding.txtSelectName.setText(user.name);
            binding.txtSelectEmail.setText(user.email);
            if (user.image != null) {
                byte[] bytes = Base64.decode(user.image, Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                binding.imgSelectUser.setImageBitmap(bmp);
            } else {
                binding.imgSelectUser.setImageDrawable(null);
            }
            binding.chkSelect.setChecked(selectedIds.contains(user.id));
            binding.getRoot().setOnClickListener(v -> {
                if (selectedIds.contains(user.id)) {
                    selectedIds.remove(user.id);
                } else {
                    selectedIds.add(user.id);
                }
                binding.chkSelect.setChecked(selectedIds.contains(user.id));
                callback.onChanged(selectedIds.size());
            });
        }
    }
}
