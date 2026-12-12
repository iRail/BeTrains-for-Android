package tof.cv.mpp.adapter;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Paint;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.view.animation.PathInterpolator;
import android.graphics.drawable.Drawable;
import android.text.Html;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.shape.CornerFamily;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import tof.cv.mpp.InfoStationActivity;
import tof.cv.mpp.InfoTrainActivity;
import tof.cv.mpp.R;
import tof.cv.mpp.Utils.Utils;
import tof.cv.mpp.bo.Alert;
import tof.cv.mpp.bo.Connection;
import tof.cv.mpp.bo.MaterialType;
import tof.cv.mpp.bo.Occupancy;
import tof.cv.mpp.bo.TrainComposition;
import tof.cv.mpp.bo.Via;

public class ConnectionAdapter extends RecyclerView.Adapter<ConnectionAdapter.ConnectionViewHolder> {
    List<Connection> connection;
    Activity c;
    ArrayList<Alert> singleAlert;
    CompositionRequestCallback callback;

    private Map<String, TrainComposition.Composition.Segments.Segment.SegmentComposition> compositions = new HashMap<>();
    private final Set<Integer> expandedPositions = new HashSet<>();
    private static final Object PAYLOAD_SHAPE = new Object();
    private RecyclerView recyclerView;

    public interface CompositionRequestCallback {
        void onCompositionNeeded(String vehicleId);
    }

    public ConnectionAdapter(List<Connection> connection, Activity a, ArrayList<Alert> singleAlert,
            CompositionRequestCallback callback) {
        this.connection = connection;
        this.c = a;
        this.singleAlert = singleAlert;
        this.callback = callback;
    }

    public void updateCompositions(
            Map<String, TrainComposition.Composition.Segments.Segment.SegmentComposition> newCompositions) {
        this.compositions.putAll(newCompositions);
        for (int pos : expandedPositions) {
            notifyItemChanged(pos);
        }
    }

    @NonNull
    @Override
    public ConnectionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.row_planner, parent, false);
        return new ConnectionViewHolder(v);
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onAttachedToRecyclerView(recyclerView);
        this.recyclerView = recyclerView;
    }

    @Override
    public void onBindViewHolder(@NonNull ConnectionViewHolder holder, int position,
            @NonNull List<Object> payloads) {
        if (payloads.contains(PAYLOAD_SHAPE)) {
            applyShape(holder, position);
        } else {
            super.onBindViewHolder(holder, position, payloads);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull final ConnectionViewHolder holder, int position) {
        final Connection conn = connection.get(position);

        boolean isExpanded = expandedPositions.contains(position);
        holder.card.setVisibility(isExpanded ? View.VISIBLE : View.GONE);

        holder.parent.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION)
                return;
            if (recyclerView != null) {
                AutoTransition transition = new AutoTransition();
                transition.setDuration(280);
                transition.setInterpolator(new PathInterpolator(0.2f, 0f, 0f, 1f));
                TransitionManager.beginDelayedTransition(recyclerView, transition);
            }
            if (expandedPositions.contains(pos)) {
                expandedPositions.remove(pos);
                holder.card.setVisibility(View.GONE);
            } else {
                expandedPositions.add(pos);
                holder.card.setVisibility(View.VISIBLE);
                requestCompositionsForConnection(conn);
            }
            // The expanded item detaches from the group: reshape it and its neighbours.
            applyShape(holder, pos);
            if (pos > 0)
                notifyItemChanged(pos - 1, PAYLOAD_SHAPE);
            if (pos < getItemCount() - 1)
                notifyItemChanged(pos + 1, PAYLOAD_SHAPE);
        });

        applyShape(holder, position);

        if (conn != null) {
            bindBasicInfo(holder, conn);
            bindAlerts(holder, conn);
            bindOccupancy(holder, conn);
            bindExpandedDetails(holder, conn);
        }
    }

    /**
     * M3 Expressive segmented list: items of a group share 6dp inner corners and
     * 2dp gaps, the group ends get 24dp corners. An expanded item detaches from
     * the group, becomes fully rounded and gets a stronger container colour.
     */
    private void applyShape(ConnectionViewHolder holder, int position) {
        if (holder.bg == null)
            return;
        Context ctx = holder.bg.getContext();
        float density = ctx.getResources().getDisplayMetrics().density;
        float outer = 24 * density;
        float inner = 6 * density;

        int total = getItemCount();
        boolean expanded = expandedPositions.contains(position);
        boolean groupTop = expanded || position == 0 || expandedPositions.contains(position - 1);
        boolean groupBottom = expanded || position == total - 1 || expandedPositions.contains(position + 1);

        float top = groupTop ? outer : inner;
        float bottom = groupBottom ? outer : inner;
        holder.bg.setShapeAppearanceModel(holder.bg.getShapeAppearanceModel().toBuilder()
                .setTopLeftCorner(CornerFamily.ROUNDED, top)
                .setTopRightCorner(CornerFamily.ROUNDED, top)
                .setBottomLeftCorner(CornerFamily.ROUNDED, bottom)
                .setBottomRightCorner(CornerFamily.ROUNDED, bottom)
                .build());

        holder.bg.setCardBackgroundColor(MaterialColors.getColor(holder.bg,
                expanded ? com.google.android.material.R.attr.colorSurfaceContainerHighest
                        : com.google.android.material.R.attr.colorSurfaceContainer));

        ViewGroup.LayoutParams lp = holder.bg.getLayoutParams();
        if (lp instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) lp;
            int side = (int) (12 * density);
            int gap = (int) (2 * density);
            int detach = (int) (8 * density);
            int marginTop = position == 0 ? (int) (8 * density) : (groupTop ? detach : 0);
            int marginBottom = position == total - 1 ? (int) (12 * density) : (groupBottom ? detach : gap);
            params.setMargins(side, marginTop, side, marginBottom);
            holder.bg.setLayoutParams(params);
        }
    }

    private void requestCompositionsForConnection(Connection conn) {
        if (conn.getVias() != null && conn.getVias().via != null) {
            for (Via via : conn.getVias().via) {
                if (!compositions.containsKey(via.getVehicle())) {
                    callback.onCompositionNeeded(via.getVehicle());
                }
            }
        }

        if (conn.getDeparture() != null && !compositions.containsKey(conn.getDeparture().getVehicle())) {
            // Not usually needed if no vias, but logic handles it
        }

        if (conn.getArrival() != null && !compositions.containsKey(conn.getArrival().getVehicle())) {
            callback.onCompositionNeeded(conn.getArrival().getVehicle());
        }
    }

    private void bindBasicInfo(ConnectionViewHolder holder, Connection conn) {
        Context ctx = holder.parent.getContext();

        holder.delayD.setText(formatDelay(conn.getDeparture().getDelay()));
        holder.delayA.setText(formatDelay(conn.getArrival().getDelay()));

        bindPlatform(holder.departure, conn.getDeparture());
        bindPlatform(holder.arrival, conn.getArrival());

        holder.triptime.setText(formatDuration(parseLong(conn.getDuration())));

        bindTime(holder.departtime, conn.getDeparture());
        bindTime(holder.arrivaltime, conn.getArrival());

        // Trip track: one bar per train, weighted by ride time, dots for transfers.
        boolean cancelled = conn.getDeparture().isCancelled() || conn.getArrival().isCancelled();
        holder.tripTrack.removeAllViews();
        List<Long> legs = new ArrayList<>();
        long legStart = conn.getDeparture().getTimeLong();
        boolean hasVias = conn.getVias() != null && conn.getVias().via != null && !conn.getVias().via.isEmpty();
        if (hasVias) {
            for (Via via : conn.getVias().via) {
                legs.add(via.getArrival().getTimeLong() - legStart);
                legStart = via.getDeparture().getTimeLong();
            }
        }
        legs.add(conn.getArrival().getTimeLong() - legStart);

        float density = ctx.getResources().getDisplayMetrics().density;
        for (int i = 0; i < legs.size(); i++) {
            if (i > 0) {
                View dot = new View(ctx);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                        (int) (6 * density), (int) (6 * density));
                dlp.setMargins((int) (3 * density), 0, (int) (3 * density), 0);
                dot.setBackgroundResource(R.drawable.bg_trip_transfer);
                holder.tripTrack.addView(dot, dlp);
            }
            View bar = new View(ctx);
            bar.setBackgroundResource(cancelled ? R.drawable.bg_trip_leg_cancelled : R.drawable.bg_trip_leg);
            holder.tripTrack.addView(bar, new LinearLayout.LayoutParams(
                    0, (int) (6 * density), Math.max(legs.get(i), 1)));
        }

        if (hasVias) {
            int changes = conn.getVias().via.size();
            holder.numberoftrains.setText(ctx.getResources()
                    .getQuantityString(R.plurals.planner_changes, changes, changes));
        } else {
            holder.numberoftrains.setText(ctx.getString(R.string.planner_direct) + " · "
                    + formatTrainName(conn.getDeparture().getVehicle()));
        }
    }

    private void bindTime(TextView tv, tof.cv.mpp.bo.Station station) {
        tv.setText(Utils.formatDate(station.getTime(), false, false));
        if (station.isCancelled()) {
            tv.setPaintFlags(tv.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            tv.setTextColor(MaterialColors.getColor(tv, R.attr.colorError));
        } else {
            tv.setPaintFlags(tv.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            tv.setTextColor(MaterialColors.getColor(tv, com.google.android.material.R.attr.colorOnSurface));
        }
    }

    /** Platform chip; switches to the error container when the platform changed. */
    private void bindPlatform(TextView chip, tof.cv.mpp.bo.Station station) {
        String platform = station.getPlatform();
        if (platform == null || platform.isEmpty() || platform.contentEquals("?")) {
            chip.setVisibility(View.INVISIBLE);
            return;
        }
        chip.setVisibility(View.VISIBLE);
        chip.setText(chip.getContext().getString(R.string.planner_platform, platform));
        boolean changed = station.getPlatforminfo() != null && station.getPlatforminfo().normal == 0;
        chip.setBackgroundResource(changed ? R.drawable.bg_platform_chip_warn : R.drawable.bg_platform_chip);
        chip.setTextColor(MaterialColors.getColor(chip, changed
                ? com.google.android.material.R.attr.colorOnErrorContainer
                : com.google.android.material.R.attr.colorOnSecondaryContainer));
    }

    private static String formatDelay(String delaySeconds) {
        long delay = parseLong(delaySeconds);
        return delay == 0 ? "" : "+" + Math.abs(delay / 60) + "′";
    }

    /** 3720 → "1 h 02", 1680 → "28 min". */
    private static String formatDuration(long seconds) {
        long minutes = Math.abs(seconds) / 60;
        long h = minutes / 60;
        long m = minutes % 60;
        if (h == 0)
            return m + " min";
        return h + " h " + (m < 10 ? "0" : "") + m;
    }

    /** "BE.NMBS.IC2310" → "IC 2310". */
    private static String formatTrainName(String vehicle) {
        if (vehicle == null)
            return "";
        return Utils.getTrainId(vehicle).replaceFirst("^([A-Za-z]+)(\\d)", "$1 $2");
    }

    private static long parseLong(String value) {
        try {
            return Long.parseLong(value);
        } catch (Exception e) {
            return 0;
        }
    }

    private void bindAlerts(ConnectionViewHolder holder, Connection conn) {
        StringBuilder text = new StringBuilder();
        StringBuilder html = new StringBuilder();
        if (conn.getAlerts() != null && conn.getAlerts().getNumber() > 0
                && conn.getAlerts().getAlertlist() != null) {
            for (Alert anAlert : conn.getAlerts().getAlertlist()) {
                boolean shared = false;
                if (singleAlert != null)
                    for (Alert aSingleAlert : singleAlert) {
                        if (aSingleAlert.getHeader().contentEquals(anAlert.getHeader()))
                            shared = true;
                    }
                // Alerts shared by every connection are already shown in the app bar.
                if (shared)
                    continue;
                if (text.length() > 0)
                    text.append("<br/>");
                text.append(anAlert.getHeader());
                html.append("<h3>").append(anAlert.getHeader()).append("</h3>");
                if (anAlert.getDescription() != null)
                    html.append(anAlert.getDescription());
            }
        }

        if (text.length() == 0) {
            holder.alertText.setVisibility(View.GONE);
            holder.alertText.setOnClickListener(null);
            return;
        }
        holder.alertText.setVisibility(View.VISIBLE);
        holder.alertText.setText(Html.fromHtml(text.toString(), Html.FROM_HTML_MODE_COMPACT));
        final String details = html.toString();
        holder.alertText.setOnClickListener(v -> {
            androidx.appcompat.app.AlertDialog d = new MaterialAlertDialogBuilder(v.getContext())
                    .setIcon(R.drawable.ic_warning)
                    .setMessage(Html.fromHtml(details, Html.FROM_HTML_MODE_COMPACT))
                    .setPositiveButton(R.string.ok, null)
                    .show();
            TextView message = d.findViewById(android.R.id.message);
            if (message != null)
                message.setMovementMethod(android.text.method.LinkMovementMethod.getInstance());
        });
    }

    private void bindOccupancy(ConnectionViewHolder holder, Connection conn) {
        Occupancy occ = conn.getDeparture() != null ? conn.getDeparture().getOccupancy() : null;
        if (occ != null && occ.getName() != null) {
            holder.occupancy.setVisibility(View.VISIBLE);
            switch (occ.getName()) {
                case Occupancy.HIGH:
                    holder.occupancy.setImageResource(R.drawable.ic_occupancy_high);
                    break;
                case Occupancy.MEDIUM:
                    holder.occupancy.setImageResource(R.drawable.ic_occupancy_medium);
                    break;
                case Occupancy.LOW:
                    holder.occupancy.setImageResource(R.drawable.ic_occupancy_low);
                    break;
                default:
                    holder.occupancy.setVisibility(View.GONE);
            }
        } else {
            holder.occupancy.setVisibility(View.GONE);
        }
    }

    private void bindExpandedDetails(ConnectionViewHolder holder, Connection conn) {
        holder.lltrains.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(holder.lltrains.getContext());

        bindStationRow(holder.departureRow, conn.getDeparture(), false);
        bindStationRow(holder.arrivalRow, conn.getArrival(), true);

        long startTime = Long.valueOf(conn.getDeparture().getTime());

        // First Train View
        View firstTrainView = inflater.inflate(R.layout.row_planner_leg, holder.lltrains, false);
        firstTrainView.setOnClickListener(view -> startTrainInfoActivity(conn.getDeparture().getVehicle()));
        holder.lltrains.addView(firstTrainView);

        if (conn.getVias() != null && conn.getVias().via != null) {

            // Train 1: Depart -> first Via
            String firstVehicleId = conn.getDeparture().getVehicle();
            // Original logic used "aVia.getVehicle()" for EACH loop iteration.
            // It seems "aVia.getVehicle()" represents the train ARRIVING at the via?
            // "aVia.getDeparture().getVehicle()" represents the train DEPARTING from the
            // via?
            // Let's assume standard logic:

            // The first LOOP iteration in original:
            // "getCompositionFromCache(aVia.getVehicle())"
            // "displayComposition(..., lltrains.getChildAt(position), aVia, prevTimeFinal)"

            // So indeed, the first view we added (Train 1) is populated by the first Via's
            // "Vehicle" property?
            // Or maybe Via.getVehicle() IS the first train.

            long prevTime = startTime;

            for (Via via : conn.getVias().via) {
                // Populate the LAST added train view (Train arriving at this Via)
                String vehicleId = via.getVehicle();
                TrainComposition.Composition.Segments.Segment.SegmentComposition output = compositions.get(vehicleId);

                View currentTrainView = holder.lltrains.getChildAt(holder.lltrains.getChildCount() - 1);
                displayComposition(output, vehicleId, currentTrainView, via, prevTime);

                // Add Station View
                View vStation = inflater.inflate(R.layout.row_via_station, holder.lltrains, false);
                vStation.setOnClickListener(view -> startStationInfoActivity(via.getDeparture().getStation(),
                        via.getArrival().getTime(), via.getStationInfo().getId()));
                holder.lltrains.addView(vStation);
                loadStations(vStation, via);

                // Add Next Train View (Departing from this Via)
                View vNextTrain = inflater.inflate(R.layout.row_planner_leg, holder.lltrains, false);
                // Transfer wait shown next to the train it waits for (not in the station row).
                TextView wait = vNextTrain.findViewById(R.id.leg_wait);
                wait.setText(formatDuration(via.getDeparture().getTimeLong() - via.getArrival().getTimeLong()));
                wait.setVisibility(View.VISIBLE);
                vStation.findViewById(R.id.tv_duration).setVisibility(View.GONE);
                vNextTrain.setOnClickListener(view -> startTrainInfoActivity(via.getDeparture().getVehicle()));
                holder.lltrains.addView(vNextTrain);

                prevTime = Long.valueOf(via.getDeparture().getTime());
            }
        }

        // Final Train (from last station/start to Arrival)
        // Original logic: "getCompositionFromCache(co.getArrival().getVehicle())"

        String lastVehicle = conn.getArrival().getVehicle();
        TrainComposition.Composition.Segments.Segment.SegmentComposition lastCompo = compositions.get(lastVehicle);

        long endTime = ((conn.getVias() == null || conn.getVias().via.size() == 0) ? conn.getDeparture().getTimeLong()
                : conn.getVias().via.get(conn.getVias().via.size() - 1).getDeparture().getTimeLong());
        long lastDuration = conn.getArrival().getTimeLong() - endTime;

        displayComposition(lastCompo, lastVehicle, holder.lltrains.getChildAt(holder.lltrains.getChildCount() - 1),
                null, lastDuration);
    }

    private void bindStationRow(View row, tof.cv.mpp.bo.Station station, boolean isEnd) {
        ((TextView) row.findViewById(R.id.station_time))
                .setText(Utils.formatDate(station.getTime(), false, false));
        ((TextView) row.findViewById(R.id.station_name)).setText(station.getStation());
        row.findViewById(R.id.station_dot).setBackgroundResource(
                isEnd ? R.drawable.bg_timeline_dot_end : R.drawable.bg_timeline_dot);
        bindPlatform(row.findViewById(R.id.station_platform), station);
        row.setOnClickListener(v -> startStationInfoActivity(station.getStation(), station.getTime(),
                station.getStationInfo() != null ? station.getStationInfo().getId() : null));
    }

    @Override
    public int getItemCount() {
        return connection.size();
    }

    private MaterialType convert(String parentType, String subType, String orientation, int firstClassSeats) {
        if (parentType.startsWith("HLE")) {
            return convertHle(parentType, subType, orientation);
        } else if (parentType.startsWith("AM") || parentType.startsWith("MR") || parentType.startsWith("AR")) {
            return convertAm(parentType, subType, orientation, firstClassSeats);
        } else if (parentType.startsWith("I") || parentType.startsWith("M")) {
            return convertCarriage(parentType, subType, orientation, firstClassSeats);
        } else {
            return new MaterialType(parentType, subType, orientation);
        }
    }

    private MaterialType convertCarriage(String parentType, String subType, String orientation, int firstClassSeats) {
        String newParentType = parentType;
        String newSubType = subType;

        switch (parentType) {
            case "M4":
                switch (subType) {
                    case "A":
                    case "AU":
                        newSubType = "B_A";
                        break;
                    case "AD":
                    case "AUD":
                        newSubType = "B_AD";
                        break;
                    case "ADX":
                        newSubType = "B_ADX";
                        break;
                    case "B":
                    case "BU":
                    case "BYU":
                        newSubType = "B_B";
                        break;
                    case "BD":
                    case "BDU":
                        newSubType = "B_BD";
                        break;
                }
                break;
            case "M6":
                switch (subType) {
                    case "BXAA":
                    case "BXCT":
                        newSubType = "BDX";
                        break;
                    case "BYU":
                        break;
                    case "BUH":
                    case "BDUH":
                    case "BAU":
                    case "BU":
                        newSubType = "B";
                        break;
                    case "AU":
                        newSubType = "A";
                        break;
                    case "BDU":
                        newSubType = "BD";
                        break;
                    case "BDAU":
                        newSubType = "ABD";
                        break;
                }
                break;
            case "I10":
                if (firstClassSeats > 0) {
                    newSubType = "B_A";
                } else {
                    newSubType = "B_B";
                }
                break;
            case "I11":
                if (subType.contains("X")) {
                    newSubType = "BDX";
                } else if (firstClassSeats > 0) {
                    newSubType = "A";
                } else {
                    newSubType = "B";
                }
                break;
        }
        return new MaterialType(newParentType, newSubType, orientation);
    }

    private MaterialType convertAm(String parentType, String subType, String orientation, int firstClassSeats) {
        String newParentType = parentType;
        String newSubType = subType;

        switch (parentType) {
            case "AM08":
            case "AM08M":
                switch (subType) {
                    case "A":
                    case "C":
                        newSubType = "0_C";
                        break;
                    case "B":
                        newSubType = "0_B";
                        break;
                }
                newParentType = "AM08";
                break;
            case "AM08P":
                newParentType = "AM08";
                switch (subType) {
                    case "A":
                    case "C":
                        newSubType = "5_C";
                        break;
                    case "B":
                        newSubType = "5_B";
                        break;
                }
                break;
            case "AM86":
                if (firstClassSeats > 0) {
                    newSubType = "R_B";
                } else {
                    newSubType = "M_B";
                }
                break;
            case "AR41":
                newParentType = "MW41";
                if (firstClassSeats > 0) {
                    newSubType = "AB";
                } else {
                    newSubType = "B";
                }
                break;
            case "AM75":
                switch (subType) {
                    case "A":
                    case "D":
                        if (firstClassSeats > 0) {
                            newSubType = "RXA_B";
                        } else {
                            newSubType = "RXB_B";
                        }
                        break;
                    case "B":
                        newSubType = "M1_B";
                        break;
                    case "C":
                        newSubType = "M2_B";
                        break;
                }
                break;
            case "AM80":
            case "AM80M":
                newParentType = "AM80";
                switch (subType) {
                    case "A":
                    case "C":
                        if (firstClassSeats > 0) {
                            newSubType = "ABDX_B";
                        } else {
                            newSubType = "BX_B";
                        }
                        break;
                    case "B":
                        newSubType = "B_B";
                        break;
                }
                break;
            case "AM62-66":
                newParentType = "AM66";
                if (firstClassSeats > 0) {
                    newSubType = "M2_B";
                } else {
                    newSubType = "M1_B";
                }
                break;
            case "AM96":
            case "AM96M":
            case "AM96P":
                newParentType = "AM96";
                switch (subType) {
                    case "A":
                    case "C":
                        if (firstClassSeats > 0) {
                            newSubType = "AX";
                        } else {
                            newSubType = "BX";
                        }
                        break;
                    case "B":
                        newSubType = "BBIC";
                        break;
                }
                break;
        }
        return new MaterialType(newParentType, newSubType, orientation);
    }

    private MaterialType convertHle(String parentType, String subType, String orientation) {
        String newParentType = parentType;
        String newSubType = subType;

        switch (parentType) {
            case "HLE18":
                newParentType += "II";
                newSubType = "";
                break;
            case "HLE11":
            case "HLE12":
            case "HLE13":
            case "HLE15":
            case "HLE16":
            case "HLE19":
            case "HLE20":
                if (subType.isEmpty()) {
                    newSubType = "B";
                }
                break;
            case "HLE21":
            case "HLE27":
                newSubType = "";
        }

        return new MaterialType(newParentType, newSubType, orientation);
    }

    class ConnectionViewHolder extends RecyclerView.ViewHolder {
        TextView delayD;
        TextView delayA;
        TextView departure;
        TextView arrival;
        TextView triptime;
        TextView departtime;
        TextView arrivaltime;
        ImageView occupancy;
        TextView numberoftrains;
        LinearLayout tripTrack;
        TextView alertText;
        LinearLayout lltrains;
        View departureRow;
        View arrivalRow;
        View parent;
        View card;
        MaterialCardView bg;

        ConnectionViewHolder(@NonNull View v) {
            super(v);
            delayD = v.findViewById(R.id.delayD);
            delayA = v.findViewById(R.id.delayA);
            departure = v.findViewById(R.id.departure);
            arrival = v.findViewById(R.id.arrival);
            triptime = v.findViewById(R.id.duration);
            departtime = v.findViewById(R.id.departtime);
            arrivaltime = v.findViewById(R.id.arrivaltime);
            occupancy = v.findViewById(R.id.occupancy);
            numberoftrains = v.findViewById(R.id.numberoftrains);
            tripTrack = v.findViewById(R.id.trip_track);
            alertText = v.findViewById(R.id.alertText);
            lltrains = v.findViewById(R.id.lltrains);
            departureRow = v.findViewById(R.id.departure_row);
            arrivalRow = v.findViewById(R.id.arrival_row);
            card = v.findViewById(R.id.card);
            this.parent = v;
            bg = (MaterialCardView) v;
        }
    }

    private void loadStations(View stationRow, Via aVia) {
        if (stationRow == null)
            return;

        TextView tvArrival = stationRow.findViewById(R.id.tv_arrival_platform);
        tvArrival.setText(aVia.getArrival().getPlatform());

        if (aVia.getArrival().getPlatforminfo() != null && aVia.getArrival().getPlatforminfo().normal == 0)
            tvArrival.setTextColor(MaterialColors.getColor(tvArrival, R.attr.colorError));

        TextView tvDeparture = stationRow.findViewById(R.id.tv_departure_platform);
        tvDeparture.setText(aVia.getDeparture().getPlatform());

        if (aVia.getDeparture().getPlatforminfo() != null && aVia.getDeparture().getPlatforminfo().normal == 0)
            tvDeparture.setTextColor(MaterialColors.getColor(tvDeparture, R.attr.colorError));

        ((TextView) stationRow.findViewById(R.id.tv_arrival_time))
                .setText(Utils.formatDate(aVia.getArrival().getTime(), false, false));
        ((TextView) stationRow.findViewById(R.id.tv_departure_time))
                .setText(Utils.formatDate(aVia.getDeparture().getTime(), false, false));
        ((TextView) stationRow.findViewById(R.id.tv_station)).setText(aVia.getName());

        long wait = aVia.getDeparture().getTimeLong() - aVia.getArrival().getTimeLong();
        ((TextView) stationRow.findViewById(R.id.tv_duration)).setText(formatDuration(wait));
    }

    private void displayComposition(TrainComposition.Composition.Segments.Segment.SegmentComposition composition,
            String name, View v, Via aVia, long prevtime) {

        if (v == null || v.findViewById(R.id.train_name) == null) {
            return;
        }

        ((TextView) v.findViewById(R.id.train_name)).setText(formatTrainName(name));

        long duration = 0;
        if (aVia != null) {
            duration = Long.valueOf(aVia.getArrival().getTime()) - prevtime;
        } else {
            duration = prevtime; // In the call for last segment, "prevtime" arg is actually duration
        }

        ((TextView) v.findViewById(R.id.tv_duration)).setText(formatDuration(duration));

        LinearProgressIndicator progress = v.findViewById(R.id.composition_progress);
        if (!compositions.containsKey(name)) {
            v.findViewById(R.id.trainiconloco).setVisibility(View.GONE);
            v.findViewById(R.id.trainicon).setVisibility(View.GONE);
            progress.show();
            return;
        }

        progress.hide();

        if (composition == null || composition.units == null || composition.units.unit == null || composition.units.unit.isEmpty()) {
            v.findViewById(R.id.trainiconloco).setVisibility(View.GONE);
            v.findViewById(R.id.trainicon).setVisibility(View.GONE);
            return;
        }

        if (composition.units.unit.size() > 1) {
            try {
                MaterialType type = composition.units.unit.get(1).materialType;
                type = convert(type.parent_type, type.sub_type.toUpperCase(), type.orientation,
                        composition.units.unit.get(1).seatsFirstClass);
                v.findViewById(R.id.trainicon).setVisibility(View.GONE);
                String path = "trains/SNCB_" + type.parent_type
                        + (type.sub_type.length() > 0 ? ("_" + type.sub_type) : "") + "_R.GIF";
                InputStream ims = c.getAssets().open(path);
                Drawable d = Drawable.createFromStream(ims, null);
                ((ImageView) v.findViewById(R.id.trainicon)).setImageDrawable(d);
                ims.close();
                v.findViewById(R.id.trainicon).setVisibility(View.VISIBLE);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }

        try {
            MaterialType type = composition.units.unit.get(0).materialType;
            type = convert(type.parent_type, type.sub_type.toUpperCase(), type.orientation,
                    composition.units.unit.get(0).seatsFirstClass);
            v.findViewById(R.id.trainiconloco).setVisibility(View.GONE);
            String path = "trains/SNCB_" + type.parent_type + (type.sub_type.length() > 0 ? ("_" + type.sub_type) : "")
                    + "_R.GIF";
            InputStream ims = c.getAssets().open(path);
            Drawable d = Drawable.createFromStream(ims, null);
            ((ImageView) v.findViewById(R.id.trainiconloco)).setImageDrawable(d);
            ims.close();
            v.findViewById(R.id.trainiconloco).setVisibility(View.VISIBLE);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private void startStationInfoActivity(String station, String time, String id) {
        Intent i = new Intent(c, InfoStationActivity.class);
        i.putExtra("Name", station);
        i.putExtra("ID", id);
        i.putExtra("timestamp", Long.valueOf(time));
        c.startActivity(i);
    }

    private void startTrainInfoActivity(String vehicle) {
        Intent i = new Intent(c, InfoTrainActivity.class);
        i.putExtra("Name", vehicle);
        c.startActivity(i);
    }
}
