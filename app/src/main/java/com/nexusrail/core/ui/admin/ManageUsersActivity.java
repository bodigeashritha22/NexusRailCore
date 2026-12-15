package com.nexusrail.core.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.MutableLiveData;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivityManageStaffBinding; // Reusing layout for consistency
import com.nexusrail.core.model.User;
import com.nexusrail.core.repository.AdminRepository;
import java.util.ArrayList;
import java.util.List;

public class ManageUsersActivity extends AppCompatActivity {
    private ActivityManageStaffBinding b;
    private AdminRepository repository;
    private UserAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityManageStaffBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.tvTitle.setText("Manage Registered Users");
        repository = new AdminRepository(this);
        
        b.rvStaff.setLayoutManager(new LinearLayoutManager(this));
        adapter = new UserAdapter(new ArrayList<>());
        b.rvStaff.setAdapter(adapter);

        b.fabAddStaff.setVisibility(View.GONE); // Only view users, don't add from here

        loadUsers();
    }

    private void loadUsers() {
        MutableLiveData<List<User>> success = new MutableLiveData<>();
        MutableLiveData<String> error = new MutableLiveData<>();
        
        repository.getAllUsers(success, error);
        
        success.observe(this, users -> {
            if (users != null) {
                adapter.updateList(users);
            }
        });

        error.observe(this, msg -> Toast.makeText(this, msg, Toast.LENGTH_SHORT).show());
    }

    class UserAdapter extends RecyclerView.Adapter<UserAdapter.ViewHolder> {
        private List<User> list;

        UserAdapter(List<User> list) { this.list = list; }

        void updateList(List<User> newList) {
            this.list = newList;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            User user = list.get(position);
            holder.text1.setText(user.getName() + " (" + user.getRole() + ")");
            holder.text1.setTextColor(getResources().getColor(android.R.color.white));
            holder.text2.setText(user.getEmail());
            holder.text2.setTextColor(getResources().getColor(android.R.color.darker_gray));
        }

        @Override
        public int getItemCount() { return list.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView text1, text2;
            ViewHolder(View v) {
                super(v);
                text1 = v.findViewById(android.R.id.text1);
                text2 = v.findViewById(android.R.id.text2);
            }
        }
    }
}
