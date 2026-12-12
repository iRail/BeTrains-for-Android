package tof.cv.mpp.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Date;

import tof.cv.mpp.R;
import tof.cv.mpp.Utils.Utils;

/**
 * Recorded delays. Each item is a file name "timestamp;delayMin;userText;trainId"
 * (format kept for backward compatibility with existing records).
 */
public class CompensationAdapter extends AbstractAdapter<String> {

    public CompensationAdapter(Context context, int textViewResourceId, ArrayList<String> items) {
        super(context, textViewResourceId, items);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View v = convertView;
        if (v == null)
            v = LayoutInflater.from(getContext()).inflate(R.layout.row_compensation, parent, false);

        int count = getCount();
        if (count == 1)
            v.setBackgroundResource(R.drawable.bg_seg_single);
        else if (position == 0)
            v.setBackgroundResource(R.drawable.bg_seg_top);
        else if (position == count - 1)
            v.setBackgroundResource(R.drawable.bg_seg_bottom);
        else
            v.setBackgroundResource(R.drawable.bg_seg_middle);

        String[] o = items.get(position).split(";", -1);
        TextView title = v.findViewById(R.id.title);
        TextView delay = v.findViewById(R.id.delay);
        TextView detail = v.findViewById(R.id.detail);
        TextView date = v.findViewById(R.id.date);

        try {
            date.setText(Utils.formatDate(new Date(Long.parseLong(o[0])), "EEE d MMM yy"));
        } catch (Exception e) {
            date.setText("");
        }
        delay.setText(o.length > 1 ? "+" + o[1] + "′" : "");
        detail.setText(o.length > 2 && !o[2].isEmpty() ? o[2]
                : getContext().getString(R.string.compensation_empty_detail));
        String train = o.length > 3 ? o[o.length - 1].replace("BE.NMBS.", "") : "";
        title.setText(train.replaceFirst("^([A-Za-z]+)(\\d)", "$1 $2"));
        return v;
    }
}
