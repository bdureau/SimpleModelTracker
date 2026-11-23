package com.bdureau.simplemodeltracker.track;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bdureau.simplemodeltracker.R;

import java.util.ArrayDeque;

public class TrackGPSTrameFragment extends Fragment {
    private static final String TAG = "TrackGPSTrameFragment";
    // only the last sentences are shown: an endless text slows down the phone
    private static final int MAX_LINES = 100;
    private final ArrayDeque<String> lines = new ArrayDeque<>();
    private boolean ViewCreated = false;
    private TextView tvRead;
    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_track_trame, container, false);
        tvRead = (TextView) view.findViewById(R.id.tvRead);
        ViewCreated = true;
        refresh();
        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        ViewCreated = false;
        tvRead = null;
    }

    public void setTrame(String trame) {
        lines.addLast(trame);
        while (lines.size() > MAX_LINES)
            lines.removeFirst();
        refresh();
    }

    private void refresh() {
        if (ViewCreated && tvRead != null)
            tvRead.setText(TextUtils.join("\n", lines));
    }

}
