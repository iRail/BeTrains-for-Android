package tof.cv.mpp;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.color.MaterialColors;

import com.google.gson.Gson;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

import tof.cv.mpp.adapter.TrafficAdapter;
import tof.cv.mpp.bo.Perturbations;

public class TrafficFragment extends Fragment {
    protected static final String TAG = "ActivityTraffic";
    private String lang;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_traffic, container, false);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        SharedPreferences settings = PreferenceManager
                .getDefaultSharedPreferences(getActivity());

        lang = this.getString(R.string.url_lang);
        if (settings.getBoolean("prefnl", false)) {
            lang = "nl";
        }

        // Hide recycler initially
        view.findViewById(R.id.recycler).setVisibility(View.GONE);

        view.findViewById(R.id.btn_link_official).setOnClickListener(v -> {
            String link = "https://www.belgiantrain.be/" + lang + "/travel-info/current/ongoing-disturbances-and-works/ongoing-works";
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(link));
            startActivity(i);
        });

        SwipeRefreshLayout swipe = view.findViewById(R.id.swipeContainer);
        swipe.setColorSchemeColors(MaterialColors.getColor(swipe, R.attr.colorPrimary));
        swipe.setProgressBackgroundColorSchemeColor(MaterialColors.getColor(swipe, R.attr.colorSurfaceContainerHigh));
        swipe.setOnRefreshListener(this::load);

        load();
    }

    /** Fetches the iRail disturbances (HttpURLConnection: Ion is broken on SDK 36). */
    private void load() {
        if (getView() != null)
            getView().findViewById(R.id.progress).setVisibility(View.VISIBLE);
        final String url = "https://api.irail.be/disturbances/?format=json&lang=" + lang;
        new Thread(() -> {
            Perturbations result = null;
            try {
                URL apiUrl = new URL(url);
                HttpURLConnection conn = (HttpURLConnection) apiUrl.openConnection();
                conn.setRequestProperty("User-Agent", "WazaBe: BeTrains " + BuildConfig.VERSION_NAME + " for Android");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                if (conn.getResponseCode() == 200) {
                    StringBuilder sb = new StringBuilder();
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                        String line;
                        while ((line = reader.readLine()) != null)
                            sb.append(line);
                    }
                    result = new Gson().fromJson(sb.toString(), Perturbations.class);
                }
                conn.disconnect();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            final Perturbations finalResult = result;
            new Handler(Looper.getMainLooper()).post(() -> onDataLoaded(finalResult));
        }).start();
    }

    private void onDataLoaded(Perturbations result) {
        if (getView() == null)
            return;

        getView().findViewById(R.id.progress).setVisibility(View.INVISIBLE);
        ((SwipeRefreshLayout) getView().findViewById(R.id.swipeContainer)).setRefreshing(false);
        try {
            if (result != null && result.disturbance != null && !result.disturbance.isEmpty()) {
                RecyclerView recyclerView = getView().findViewById(R.id.recycler);
                recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
                TrafficAdapter adapter = new TrafficAdapter(getContext(), result);
                recyclerView.setAdapter(adapter);
                recyclerView.setVisibility(View.VISIBLE);
                getView().findViewById(android.R.id.empty).setVisibility(View.GONE);
            } else {
                getView().findViewById(R.id.recycler).setVisibility(View.GONE);
                TextView empty = getView().findViewById(android.R.id.empty);
                empty.setVisibility(View.VISIBLE);
                empty.setText(result != null ? R.string.issues_empty : R.string.check_connection);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        try {
            ((AppCompatActivity) getActivity()).getSupportActionBar().setTitle(R.string.nav_drawer_issues);
            ((AppCompatActivity) getActivity()).getSupportActionBar().setSubtitle(null);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
