package com.example.loginui.db;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface NoteDao {
    @Query("SELECT * FROM notes WHERE username = :username")
    List<Note> getNotesByUsername(String username);

    @Query("SELECT * FROM notes WHERE username = :username ORDER BY date DESC")
    List<Note> getNotesByUsernameNewestFirst(String username);

    @Query("SELECT * FROM notes WHERE username = :username ORDER BY date ASC")
    List<Note> getNotesByUsernameOldestFirst(String username);

    @Query("SELECT * FROM notes WHERE username = :username ORDER BY LENGTH(content) DESC")
    List<Note> getNotesByUsernameLongestFirst(String username);

    @Query("SELECT * FROM notes WHERE username = :username ORDER BY LENGTH(content) ASC")
    List<Note> getNotesByUsernameShortestFirst(String username);

    @Insert
    void insertNote(Note note);

    @Update
    void updateNote(Note note);

    @Delete
    void deleteNote(Note note);

    @Query("DELETE FROM notes WHERE id = :noteId")
    void deleteNoteById(int noteId);
}

