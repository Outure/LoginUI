package com.example.loginui.db;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "notes")
public class Note {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String title;        // 标题
    public String content;      // 内容
    public String date;         // 日期
    public String username;     // 所属用户

    public Note(String title, String content, String date, String username) {
        this.title = title;
        this.content = content;
        this.date = date;
        this.username = username;
    }
}

