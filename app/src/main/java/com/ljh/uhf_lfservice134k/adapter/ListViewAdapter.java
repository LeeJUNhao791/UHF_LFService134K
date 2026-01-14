package com.ljh.uhf_lfservice134k.adapter;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;

import com.ljh.uhf_lfservice134k.bean.EPC;

import java.util.ArrayList;
import java.util.List;

public class ListViewAdapter extends BaseAdapter {
    private List<EPC> datas;
    private LayoutInflater mInflater;

    private static final String TAG = "ListViewAdapter";

    public ListViewAdapter(Context context) {
        mInflater = LayoutInflater.from(context);
    }

    public void setData(List<EPC> data) {
        datas = new ArrayList<>();
        datas = data;
        Log.e(TAG, "setData: " + data.size() );
    }
    @Override
    public int getCount() {
        return 0;
    }

    @Override
    public Object getItem(int i) {
        return null;
    }

    @Override
    public long getItemId(int i) {
        return 0;
    }

    @Override
    public View getView(int i, View view, ViewGroup viewGroup) {
        return null;
    }
}
