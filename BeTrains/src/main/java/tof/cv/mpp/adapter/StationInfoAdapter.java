package tof.cv.mpp.adapter;

import android.content.Context;
import android.graphics.Paint;
import android.text.Html;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;

import tof.cv.mpp.R;
import tof.cv.mpp.Utils.Utils;
import tof.cv.mpp.bo.Occupancy;
import tof.cv.mpp.bo.Station;

/**
 * Liveboard rows — M3 Expressive segmented list (24dp group ends, 6dp inner
 * corners, 2dp gaps provided by the ListView divider).
 */
public class StationInfoAdapter extends ArrayAdapter<Station.StationDeparture> {

    public StationInfoAdapter(Context context, int textViewResourceId,
                              ArrayList<Station.StationDeparture> items) {
        super(context, textViewResourceId, items);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View v = convertView;
        if (v == null) {
            v = LayoutInflater.from(getContext()).inflate(R.layout.row_info_station, parent, false);
        }

        int count = getCount();
        if (count == 1)
            v.setBackgroundResource(R.drawable.bg_seg_single);
        else if (position == 0)
            v.setBackgroundResource(R.drawable.bg_seg_top);
        else if (position == count - 1)
            v.setBackgroundResource(R.drawable.bg_seg_bottom);
        else
            v.setBackgroundResource(R.drawable.bg_seg_middle);

        Station.StationDeparture trainstop = getItem(position);
        if (trainstop != null) {
            View platformTile = v.findViewById(R.id.platform_tile);
            TextView platformLabel = v.findViewById(R.id.platform_label);
            TextView platform = v.findViewById(R.id.tv_platform);
            TextView time = v.findViewById(R.id.tv_time);
            TextView delay = v.findViewById(R.id.tv_delay);
            TextView station = v.findViewById(R.id.tv_station);
            TextView train = v.findViewById(R.id.tv_train);
            ImageView alert = v.findViewById(R.id.alert);
            ImageView occupancy = v.findViewById(R.id.occupancy);

            alert.setVisibility(trainstop.getAlerts() != null && trainstop.getAlerts().getNumber() > 0
                    ? View.VISIBLE : View.GONE);

            station.setText(Html.fromHtml(trainstop.getStation().replace(" [NMBS/SNCB]", "")));

            time.setText(Utils.formatDate(trainstop.getTime(), false, false));
            if (trainstop.isCancelled()) {
                time.setPaintFlags(time.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                time.setTextColor(MaterialColors.getColor(time, R.attr.colorError));
                station.setTextColor(MaterialColors.getColor(station, R.attr.colorOnSurfaceVariant));
            } else {
                time.setPaintFlags(time.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
                time.setTextColor(MaterialColors.getColor(time, R.attr.colorOnSurface));
                station.setTextColor(MaterialColors.getColor(station, R.attr.colorOnSurface));
            }

            String delayText = "";
            try {
                int d = Integer.parseInt(trainstop.getDelay()) / 60;
                if (d != 0)
                    delayText = "+" + d + "′";
            } catch (Exception e) {
                delayText = trainstop.getDelay();
            }
            delay.setText(delayText);
            delay.setVisibility(delayText.isEmpty() ? View.GONE : View.VISIBLE);

            String platformName = trainstop.getPlatforminfo() != null ? trainstop.getPlatforminfo().name : null;
            if (platformName == null || platformName.isEmpty() || platformName.contentEquals("?")) {
                platformTile.setVisibility(View.INVISIBLE);
            } else {
                platformTile.setVisibility(View.VISIBLE);
                platform.setText(platformName);
                boolean changed = trainstop.getPlatforminfo().normal == 0;
                platformTile.setBackgroundResource(changed ? R.drawable.bg_platform_tile_warn : R.drawable.bg_platform_tile);
                int onColor = MaterialColors.getColor(platform,
                        changed ? R.attr.colorOnErrorContainer : R.attr.colorOnSecondaryContainer);
                platform.setTextColor(onColor);
                platformLabel.setTextColor(onColor);
            }

            train.setText(Utils.getTrainId(trainstop.getVehicle()).replaceFirst("^([A-Za-z]+)(\\d)", "$1 $2"));

            occupancy.setVisibility(View.GONE);
            if (trainstop.getOccupancy() != null && trainstop.getOccupancy().getName() != null)
                switch (trainstop.getOccupancy().getName()) {
                    case Occupancy.HIGH:
                        occupancy.setImageResource(R.drawable.ic_occupancy_high);
                        occupancy.setVisibility(View.VISIBLE);
                        break;
                    case Occupancy.MEDIUM:
                        occupancy.setImageResource(R.drawable.ic_occupancy_medium);
                        occupancy.setVisibility(View.VISIBLE);
                        break;
                    case Occupancy.LOW:
                        occupancy.setImageResource(R.drawable.ic_occupancy_low);
                        occupancy.setVisibility(View.VISIBLE);
                        break;
                    default:
                        break;
                }
        }
        return v;
    }
}
