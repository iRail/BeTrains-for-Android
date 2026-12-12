package tof.cv.mpp.adapter;

import android.content.Context;
import android.content.Intent;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;

import tof.cv.mpp.InfoStationActivity;
import tof.cv.mpp.R;
import tof.cv.mpp.Utils.Utils;
import tof.cv.mpp.bo.Alert;
import tof.cv.mpp.bo.Alerts;
import tof.cv.mpp.bo.Vehicle;

/**
 * Train details — M3 Expressive timeline.
 * Rows: [summary] [alerts?] [stop, stop, …]. Travelled rail is drawn in the
 * primary colour, the upcoming stop gets an emphasised ring.
 */
public class TrainInfoAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_HEADER = 0;   // alerts
    private static final int TYPE_ITEM = 1;     // stop
    private static final int TYPE_SUMMARY = 2;  // train badge + route

    ArrayList<Vehicle.VehicleStop> list;
    String train;
    Alerts alerts;
    boolean hasAlerts;
    /** Index of the next stop the train will reach, or -1 if not running. */
    private final int nextIndex;

    public TrainInfoAdapter(ArrayList<Vehicle.VehicleStop> list, Context context, Alerts alerts, String train) {
        this.list = list;
        this.alerts = alerts;
        this.train = train;
        hasAlerts = (alerts != null && alerts.getNumber() > 0);

        int next = -1;
        boolean anyLeft = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).hasLeft()) {
                anyLeft = true;
            } else if (anyLeft) {
                next = i;
                break;
            }
        }
        nextIndex = next;
    }

    private int headerCount() {
        return 1 + (hasAlerts ? 1 : 0);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_SUMMARY)
            return new VHSummary(inflater.inflate(R.layout.row_info_train_summary, parent, false));
        if (viewType == TYPE_HEADER)
            return new VHHeader(inflater.inflate(R.layout.row_info_train_alert, parent, false));
        return new InfotrainHolder(inflater.inflate(R.layout.row_info_train, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holderParam, int position) {
        if (holderParam instanceof VHSummary) {
            bindSummary((VHSummary) holderParam);
        } else if (holderParam instanceof VHHeader) {
            bindAlerts((VHHeader) holderParam);
        } else if (holderParam instanceof InfotrainHolder) {
            bindStop((InfotrainHolder) holderParam, position - headerCount());
        }
    }

    private void bindSummary(VHSummary holder) {
        Context ctx = holder.itemView.getContext();
        holder.train.setText(formatTrainName(train));
        if (list.isEmpty()) {
            holder.route.setText("");
            holder.status.setText("");
            return;
        }
        holder.route.setText(Html.fromHtml(list.get(0).getStation() + " → "
                + list.get(list.size() - 1).getStation()));

        // Current delay: the one announced for the next stop (or the last stop if finished).
        Vehicle.VehicleStop ref = nextIndex >= 0 ? list.get(nextIndex) : list.get(list.size() - 1);
        int delayMin = ref.getDelayinMin();
        if (delayMin > 0) {
            holder.status.setText(ctx.getString(R.string.info_train_delay, delayMin));
            holder.status.setTextColor(MaterialColors.getColor(holder.status, R.attr.colorError));
        } else {
            holder.status.setText(R.string.info_train_on_time);
            holder.status.setTextColor(MaterialColors.getColor(holder.status, R.attr.colorOnSurfaceVariant));
        }
    }

    private void bindAlerts(VHHeader holder) {
        holder.train = formatTrainName(train);
        StringBuilder text = new StringBuilder();
        StringBuilder html = new StringBuilder();
        if (alerts.getAlertlist() != null)
            for (Alert anAlert : alerts.getAlertlist()) {
                if (text.length() > 0)
                    text.append(" · ");
                text.append(anAlert.getHeader());
                html.append("<h3>").append(anAlert.getHeader()).append("</h3>");
                html.append(anAlert.getDescription());
            }
        holder.html = html.toString();
        holder.alert.setText(Html.fromHtml(text.toString()));
    }

    private void bindStop(InfotrainHolder holder, int index) {
        Vehicle.VehicleStop o = list.get(index);
        holder.item = o;
        holder.station.setText(Html.fromHtml(o.getStation()));

        // Platform chip
        String platform = o.getPlatforminfo() != null ? o.getPlatforminfo().name : null;
        if (platform == null || platform.isEmpty() || platform.contentEquals("?")) {
            holder.platform.setVisibility(View.INVISIBLE);
        } else {
            holder.platform.setVisibility(View.VISIBLE);
            holder.platform.setText(holder.platform.getContext().getString(R.string.planner_platform, platform));
            boolean changed = o.getPlatforminfo().normal == 0;
            holder.platform.setBackgroundResource(changed ? R.drawable.bg_platform_chip_warn : R.drawable.bg_platform_chip);
            holder.platform.setTextColor(MaterialColors.getColor(holder.platform,
                    changed ? R.attr.colorOnErrorContainer : R.attr.colorOnSecondaryContainer));
        }

        // Time + delay
        holder.time.setText(Utils.formatDate(o.getTime(), false, false));
        int delayMin = o.getDelayinMin();
        holder.delay.setText(delayMin != 0 ? "+" + delayMin + "′" : "");
        holder.delay.setVisibility(delayMin != 0 ? View.VISIBLE : View.GONE);

        // Timeline
        boolean first = index == 0;
        boolean last = index == list.size() - 1;
        boolean past = o.hasLeft();
        boolean next = index == nextIndex;
        holder.railUp.setVisibility(first ? View.INVISIBLE : View.VISIBLE);
        holder.railDown.setVisibility(last ? View.INVISIBLE : View.VISIBLE);
        if (!first)
            holder.railUp.setBackgroundResource(list.get(index - 1).hasLeft()
                    ? R.drawable.bg_rail_done : R.drawable.bg_rail_todo);
        holder.railDown.setBackgroundResource(past ? R.drawable.bg_rail_done : R.drawable.bg_rail_todo);
        holder.dot.setBackgroundResource(next ? R.drawable.bg_stop_dot_next
                : past ? R.drawable.bg_stop_dot_done : R.drawable.bg_stop_dot_todo);

        // Text emphasis: passed stops recede, the next stop stands out.
        int onSurface = MaterialColors.getColor(holder.station, R.attr.colorOnSurface);
        int onVariant = MaterialColors.getColor(holder.station, R.attr.colorOnSurfaceVariant);
        holder.station.setTextColor(past ? onVariant : onSurface);
        holder.station.setTypeface(null, next ? Typeface.BOLD : Typeface.NORMAL);
        holder.time.setTextColor(past ? onVariant : onSurface);

        if (o.isCancelled()) {
            holder.time.setPaintFlags(holder.time.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.time.setTextColor(MaterialColors.getColor(holder.time, R.attr.colorError));
            holder.station.setPaintFlags(holder.station.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            holder.time.setPaintFlags(holder.time.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            holder.station.setPaintFlags(holder.station.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        }
    }

    /** "BE.NMBS.IC1531" → "IC 1531". */
    private static String formatTrainName(String vehicle) {
        if (vehicle == null)
            return "";
        return Utils.getTrainId(vehicle).replaceFirst("^([A-Za-z]+)(\\d)", "$1 $2");
    }

    @Override
    public int getItemCount() {
        return list.size() + headerCount();
    }

    @Override
    public int getItemViewType(int position) {
        if (position == 0)
            return TYPE_SUMMARY;
        if (hasAlerts && position == 1)
            return TYPE_HEADER;
        return TYPE_ITEM;
    }

    public static class InfotrainHolder extends RecyclerView.ViewHolder implements View.OnClickListener {
        TextView time;
        TextView delay;
        TextView station;
        View dot;
        View railUp;
        View railDown;
        TextView platform;
        Vehicle.VehicleStop item;

        public InfotrainHolder(View v) {
            super(v);
            v.setOnClickListener(this);
            time = v.findViewById(R.id.time);
            delay = v.findViewById(R.id.delay);
            station = v.findViewById(R.id.station);
            dot = v.findViewById(R.id.left);
            railUp = v.findViewById(R.id.rail_up);
            railDown = v.findViewById(R.id.rail_down);
            platform = v.findViewById(R.id.platform);
        }

        @Override
        public void onClick(View view) {
            if (item == null)
                return;
            Intent i = new Intent(view.getContext(), InfoStationActivity.class);
            i.putExtra("Name", item.getStation());
            i.putExtra("ID", item.getStationInfo().getId());
            i.putExtra("timestamp", item.getTime());
            view.getContext().startActivity(i);
        }
    }

    public static class VHSummary extends RecyclerView.ViewHolder {
        TextView train;
        TextView route;
        TextView status;

        public VHSummary(View v) {
            super(v);
            train = v.findViewById(R.id.summary_train);
            route = v.findViewById(R.id.summary_route);
            status = v.findViewById(R.id.summary_status);
        }
    }

    public static class VHHeader extends RecyclerView.ViewHolder implements View.OnClickListener {
        TextView alert;
        String html = "";
        String train;

        public VHHeader(View v) {
            super(v);
            v.setOnClickListener(this);
            alert = v.findViewById(R.id.alert);
        }

        @Override
        public void onClick(View view) {
            AlertDialog d = new MaterialAlertDialogBuilder(view.getContext())
                    .setIcon(R.drawable.ic_warning)
                    .setTitle(train)
                    .setMessage(Html.fromHtml(html))
                    .setPositiveButton(R.string.ok, null)
                    .create();
            d.show();
            TextView message = d.findViewById(android.R.id.message);
            if (message != null)
                message.setMovementMethod(LinkMovementMethod.getInstance());
        }
    }
}
