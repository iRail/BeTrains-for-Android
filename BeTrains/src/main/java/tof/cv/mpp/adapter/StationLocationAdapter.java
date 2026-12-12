package tof.cv.mpp.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Locale;

import tof.cv.mpp.R;
import tof.cv.mpp.bo.StationLocation;

/** Closest stations — segmented list with distance chip and walking estimate. */
public class StationLocationAdapter extends ArrayAdapter<StationLocation> {

    /** Average walking speed, metres per minute (5 km/h). */
    private static final double WALK_M_PER_MIN = 83.3;

    public StationLocationAdapter(Context context, int rowResourceId, ArrayList<StationLocation> items) {
        super(context, rowResourceId, items);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View v = convertView;
        if (v == null)
            v = LayoutInflater.from(getContext()).inflate(R.layout.row_closest, parent, false);

        int count = getCount();
        if (count == 1)
            v.setBackgroundResource(R.drawable.bg_seg_single);
        else if (position == 0)
            v.setBackgroundResource(R.drawable.bg_seg_top);
        else if (position == count - 1)
            v.setBackgroundResource(R.drawable.bg_seg_bottom);
        else
            v.setBackgroundResource(R.drawable.bg_seg_middle);

        StationLocation station = getItem(position);
        if (station != null) {
            TextView tvName = v.findViewById(R.id.tv_name);
            TextView tvWalk = v.findViewById(R.id.tv_gps);
            TextView tvDistance = v.findViewById(R.id.tv_dis);
            tvName.setText(station.getStation());
            double metres = station.getAway();
            tvDistance.setText(formatDistance(metres));
            int minutes = (int) Math.max(1, Math.round(metres / WALK_M_PER_MIN));
            if (metres < 5000) {
                tvWalk.setVisibility(View.VISIBLE);
                tvWalk.setText(getContext().getString(R.string.closest_walk, minutes));
            } else {
                tvWalk.setVisibility(View.GONE);
            }
        }
        return v;
    }

    /** 850 → "850 m", 1234 → "1.2 km" (locale decimal separator). */
    public static String formatDistance(double metres) {
        if (metres < 1000)
            return Math.round(metres / 10) * 10 + " m";
        return String.format(Locale.getDefault(), "%.1f km", metres / 1000);
    }

    public static double distance(double sLat, double sLon, double eLat, double eLon) {
        double d2r = (Math.PI / 180);
        double dlong = (eLon - sLon) * d2r;
        double dlat = (eLat - sLat) * d2r;
        double a = Math.pow(Math.sin(dlat / 2.0), 2)
                + Math.cos(sLat * d2r) * Math.cos(eLat * d2r) * Math.pow(Math.sin(dlong / 2.0), 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return 6367 * c * 1000;
    }
}
