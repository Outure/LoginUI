package com.example.loginui;

import android.content.Context;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.example.loginui.db.Note;

import java.util.List;

public class NoteAdapter extends BaseAdapter {
    private final Context context;
    private List<Note> notes;
    private int noteFontColor;
    private float noteFontSizeSp;

    public NoteAdapter(Context context, List<Note> notes) {
        this.context = context;
        this.notes = notes;
        loadFontSettings();
    }

    private void loadFontSettings() {
        // 使用全局字体工具，但为日记设置独立的默认颜色
        int globalColor = FontUtils.getSavedFontColor(context);
        // 检查是否为默认灰色，如果是则改为黑色（日记专用）
        if (globalColor == FontUtils.DEFAULT_FONT_COLOR) {
            noteFontColor = 0xFF000000; // 日记默认黑色
        } else {
            noteFontColor = globalColor; // 用户自定义颜色
        }
        noteFontSizeSp = FontUtils.getSavedFontSp(context);
        if (noteFontSizeSp <= 0f) noteFontSizeSp = FontUtils.BASE_SP;
    }

    public void updateNotes(List<Note> newNotes) {
        this.notes = newNotes;
        loadFontSettings();
        notifyDataSetChanged();
    }

    @Override
    public int getCount() { return notes.size(); }

    @Override
    public Object getItem(int position) { return notes.get(position); }

    @Override
    public long getItemId(int position) { return notes.get(position).id; }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        Note note = notes.get(position);

        if (convertView == null) {
            // 使用统一布局（Material卡片样式）
            convertView = LayoutInflater.from(context).inflate(R.layout.item_note, parent, false);
            holder = new ViewHolder();
            holder.tvTitle = convertView.findViewById(R.id.tv_note_title);
            holder.tvContent = convertView.findViewById(R.id.tv_note_content);
            holder.tvDate = convertView.findViewById(R.id.tv_note_date);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        // 标题
        if (note.title != null && !note.title.trim().isEmpty()) {
            holder.tvTitle.setVisibility(View.VISIBLE);
            holder.tvTitle.setText(note.title.trim());
            holder.tvTitle.setTextColor(noteFontColor);
            holder.tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, noteFontSizeSp);
        } else {
            holder.tvTitle.setVisibility(View.GONE);
        }

        // 内容与日期
        holder.tvContent.setText(note.content);
        holder.tvContent.setTextColor(noteFontColor);
        holder.tvContent.setTextSize(TypedValue.COMPLEX_UNIT_SP, Math.max(10f, noteFontSizeSp * 0.9f));

        holder.tvDate.setText(note.date);
        holder.tvDate.setTextColor(0xFF888888);
        holder.tvDate.setTextSize(TypedValue.COMPLEX_UNIT_SP, Math.max(8f, noteFontSizeSp * 0.75f));

        return convertView;
    }

    static class ViewHolder {
        TextView tvTitle;
        TextView tvContent;
        TextView tvDate;
    }
}
