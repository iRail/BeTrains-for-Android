package tof.cv.mpp.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CursorAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.android.material.color.MaterialColors;

import tof.cv.mpp.R;
import tof.cv.mpp.Utils.DbAdapterConnection;

/**
 * Favourites (stations, trains, trips) — M3 Expressive segmented list with a
 * tonal icon tile per type.
 */
public class FavAdapter extends CursorAdapter {

    private static final int TYPE_STATION = 1;
    private static final int TYPE_TRAIN = 2;
    private static final int TYPE_TRIP = 3;

    public FavAdapter(Context context, Cursor c) {
        super(context, c, 0);
    }

    @Override
    public View newView(Context context, Cursor cursor, ViewGroup parent) {
        return LayoutInflater.from(context).inflate(R.layout.row_favorite, parent, false);
    }

    @Override
    public void bindView(View view, Context context, Cursor cursor) {
        ImageView icon = view.findViewById(R.id.icon);
        TextView nameTv = view.findViewById(R.id.firstLine);
        TextView typeTv = view.findViewById(R.id.secondLine);

        String name = cursor.getString(cursor.getColumnIndex(DbAdapterConnection.KEY_FAV_NAME));
        String nameTwo = cursor.getString(cursor.getColumnIndex(DbAdapterConnection.KEY_FAV_NAMETWO));
        int type = cursor.getInt(cursor.getColumnIndex(DbAdapterConnection.KEY_FAV_TYPE));

        int container;
        int onContainer;
        switch (type) {
            case TYPE_TRAIN:
                typeTv.setText(R.string.train);
                nameTv.setText(name != null ? name.replace("BE.NMBS.", "") : "");
                icon.setImageResource(R.drawable.ic_train);
                container = R.attr.colorPrimaryContainer;
                onContainer = R.attr.colorOnPrimaryContainer;
                break;
            case TYPE_TRIP:
                typeTv.setText(R.string.trip);
                nameTv.setText(name + " → " + nameTwo);
                icon.setImageResource(R.drawable.ic_route);
                container = R.attr.colorTertiaryContainer;
                onContainer = R.attr.colorOnTertiaryContainer;
                break;
            case TYPE_STATION:
            default:
                typeTv.setText(R.string.station);
                nameTv.setText(name);
                icon.setImageResource(R.drawable.ic_place);
                container = R.attr.colorSecondaryContainer;
                onContainer = R.attr.colorOnSecondaryContainer;
                break;
        }
        icon.setBackgroundTintList(ColorStateList.valueOf(MaterialColors.getColor(icon, container)));
        icon.setImageTintList(ColorStateList.valueOf(MaterialColors.getColor(icon, onContainer)));

        // Segmented list corners
        int position = cursor.getPosition();
        int count = cursor.getCount();
        if (count == 1)
            view.setBackgroundResource(R.drawable.bg_seg_single);
        else if (position == 0)
            view.setBackgroundResource(R.drawable.bg_seg_top);
        else if (position == count - 1)
            view.setBackgroundResource(R.drawable.bg_seg_bottom);
        else
            view.setBackgroundResource(R.drawable.bg_seg_middle);
    }
}
