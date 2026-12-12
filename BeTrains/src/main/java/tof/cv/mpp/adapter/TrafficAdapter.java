package tof.cv.mpp.adapter;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;

import tof.cv.mpp.R;
import tof.cv.mpp.bo.Perturbations;

/** Traffic issues — M3 Expressive segmented list; tap for the full text. */
public class TrafficAdapter extends RecyclerView.Adapter<TrafficAdapter.ViewHolder> {

    private final Context context;
    private final ArrayList<Perturbations.Perturbation> items;
    private final DateFormat dateFormat;
    private final DateFormat timeFormat;

    public TrafficAdapter(Context context, Perturbations list) {
        this.context = context;
        this.items = list.disturbance != null ? list.disturbance : new ArrayList<>();
        this.dateFormat = android.text.format.DateFormat.getDateFormat(context);
        this.timeFormat = android.text.format.DateFormat.getTimeFormat(context);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.row_rss, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Perturbations.Perturbation item = items.get(position);

        holder.listTitle.setText(item.title);
        holder.message.setText(item.description != null
                ? Html.fromHtml(item.description, Html.FROM_HTML_MODE_COMPACT) : "");

        Date d = new Date(item.timestamp * 1000);
        holder.listPubdate.setText(dateFormat.format(d) + " " + timeFormat.format(d));

        boolean works = "planned".equals(item.type);
        holder.typeLabel.setText(works ? R.string.traffic_type_works : R.string.traffic_type_disruption);
        holder.typeIcon.setImageResource(works ? R.drawable.ic_construction : R.drawable.ic_warning);
        holder.typeIcon.setBackgroundTintList(ColorStateList.valueOf(MaterialColors.getColor(holder.typeIcon,
                works ? R.attr.colorTertiaryContainer : R.attr.colorErrorContainer)));
        holder.typeIcon.setImageTintList(ColorStateList.valueOf(MaterialColors.getColor(holder.typeIcon,
                works ? R.attr.colorOnTertiaryContainer : R.attr.colorOnErrorContainer)));

        int count = getItemCount();
        if (count == 1)
            holder.itemView.setBackgroundResource(R.drawable.bg_seg_single);
        else if (position == 0)
            holder.itemView.setBackgroundResource(R.drawable.bg_seg_top);
        else if (position == count - 1)
            holder.itemView.setBackgroundResource(R.drawable.bg_seg_bottom);
        else
            holder.itemView.setBackgroundResource(R.drawable.bg_seg_middle);

        holder.itemView.setOnClickListener(v -> showDetails(item));
    }

    private void showDetails(Perturbations.Perturbation item) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context)
                .setTitle(item.title)
                .setMessage(item.description != null
                        ? Html.fromHtml(item.description, Html.FROM_HTML_MODE_COMPACT) : "")
                .setPositiveButton(android.R.string.ok, null);
        if (item.link != null && item.link.startsWith("http"))
            builder.setNeutralButton(R.string.traffic_open_link, (dialog, which) ->
                    context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(item.link))));
        AlertDialog d = builder.show();
        TextView message = d.findViewById(android.R.id.message);
        if (message != null)
            message.setMovementMethod(LinkMovementMethod.getInstance());
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView listTitle;
        final TextView listPubdate;
        final TextView message;
        final TextView typeLabel;
        final ImageView typeIcon;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            listTitle = itemView.findViewById(R.id.listtitle);
            listPubdate = itemView.findViewById(R.id.listpubdate);
            message = itemView.findViewById(R.id.message);
            typeLabel = itemView.findViewById(R.id.type_label);
            typeIcon = itemView.findViewById(R.id.type_icon);
        }
    }
}
