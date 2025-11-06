package com.example.loginui.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface UserDao {
    @Query("SELECT * FROM users")
    List<User> getAllUsers();

    @Query("SELECT * FROM users WHERE username = :username")
    User getUserByUsername(String username);

    @Insert
    void insertUser(User user);

    @Query("DELETE FROM users WHERE username = :username")
    void deleteUserByUsername(String username);

    @Query("UPDATE users SET password = :newPassword WHERE username = :username")
    void updateUserPassword(String username, String newPassword);
}

