package tof.cv.mpp;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.preference.PreferenceManager;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.ListFragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import android.util.Log;
import android.view.ContextMenu;
import android.view.ContextMenu.ContextMenuInfo;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.color.MaterialColors;
import com.google.gson.Gson;
import com.koushikdutta.async.future.FutureCallback;
import com.koushikdutta.ion.Ion;
import com.google.firebase.crashlytics.FirebaseCrashlytics;
import com.squareup.picasso.Picasso;
import com.squareup.picasso.Target;

import java.util.Date;

import tof.cv.mpp.Utils.ChatRooms;
import tof.cv.mpp.Utils.DbAdapterConnection;
import tof.cv.mpp.Utils.Utils;
import tof.cv.mpp.adapter.StationInfoAdapter;
import tof.cv.mpp.bo.Station;

public class InfoStationFragment extends ListFragment {
    protected static final String TAG = "InfoStationFragment";
    private Station currentStation;
    private TextView mTitleText;
    private long timestamp;
    private String stationString;
    private String id;
    private SwipeRefreshLayout swipeContainer;

    private Target t = new Target() {
        public void onBitmapLoaded(Bitmap bitmapPic, Picasso.LoadedFrom from) {
            try {
                ((ImageView) getView().findViewById(R.id.image_header)).setImageBitmap(bitmapPic);
            } catch (Exception e) {
                e.printStackTrace();
            }

        }

        @Override
        public void onBitmapFailed(Exception e, Drawable errorDrawable) {

        }

        public void onBitmapFailed(Drawable errorDrawable) {
            try {// Strange bugs in console To investigate
                getView().findViewById(R.id.Button_pic).setVisibility(View.VISIBLE);
                getView().findViewById(R.id.image_header).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        ((InfoStationActivity) getActivity()).pic(null);
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        public void onPrepareLoad(Drawable placeHolderDrawable) {
        }

    };

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_info_station, container, false);
        applyInsets(root);
        return root;
    }

    /**
     * Edge-to-edge: the hero photo goes behind the status bar, the toolbar is
     * pushed below it, and the list keeps clear of the navigation bar.
     */
    private void applyInsets(View root) {
        final View toolbar = root.findViewById(R.id.my_awesome_toolbar);
        final View listPane = root.findViewById(R.id.info_list_pane);
        final View list = root.findViewById(android.R.id.list);
        final boolean sideBySide = root.findViewById(R.id.station_hero) != null
                && ((android.widget.LinearLayout) root).getOrientation() == android.widget.LinearLayout.HORIZONTAL;
        final int listBottom = list.getPaddingBottom();
        final View hero = root.findViewById(R.id.station_hero);
        final int heroHeight = hero.getLayoutParams().height; // fixed in portrait, MATCH_PARENT in landscape
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, 0, bars.right, 0);
            toolbar.setPadding(toolbar.getPaddingLeft(), bars.top, toolbar.getPaddingRight(), 0);
            if (heroHeight > 0) {
                ViewGroup.LayoutParams lp = hero.getLayoutParams();
                lp.height = heroHeight + bars.top;
                hero.setLayoutParams(lp);
            }
            if (sideBySide && listPane != null)
                listPane.setPadding(0, bars.top, 0, 0);
            list.setPadding(list.getPaddingLeft(), list.getPaddingTop(), list.getPaddingRight(),
                    listBottom + bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    /**
     * Called when the activity is first created.
     */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        mTitleText = (TextView) getView().findViewById(R.id.title);
        // registerForContextMenu(getListView());

        final View prevButton = getView().findViewById(R.id.Button_prev);
        final View nextButton = getView().findViewById(R.id.Button_next);
        nextButton.setOnClickListener(new Button.OnClickListener() {
            public void onClick(View v) {

                timestamp += (60 * 60 * 1000);
                searchThread();
            }
        });

        prevButton.setOnClickListener(new Button.OnClickListener() {
            public void onClick(View v) {

                timestamp -= (60 * 60 * 1000);
                searchThread();
            }
        });

        setHasOptionsMenu(true);

        swipeContainer = (SwipeRefreshLayout) getView().findViewById(R.id.swipeContainer);
        if (swipeContainer != null) {
            swipeContainer.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
                @Override
                public void onRefresh() {
                    searchThread();
                }
            });
            swipeContainer.setColorSchemeColors(
                    MaterialColors.getColor(swipeContainer, R.attr.colorPrimary));
            swipeContainer.setProgressBackgroundColorSchemeColor(
                    MaterialColors.getColor(swipeContainer, R.attr.colorSurfaceContainerHigh));
        }

    }

    @Override
    public void onListItemClick(ListView parent, View view, int position, long id) {
        Station.StationDeparture stop = (Station.StationDeparture) getListAdapter()
                .getItem(position);
        Intent i = new Intent(getActivity(), InfoTrainActivity.class);
        i.putExtra("Name", stop.getVehicle());
        i.putExtra("timestamp", stop.getTime());
        startActivity(i);

    }

    public void displayInfo(String station, long timestamp, String id) {
        if (timestamp != 0)
            this.timestamp = timestamp;
        else
            this.timestamp = System.currentTimeMillis();

        this.stationString = station;
        if (getView() != null && getView().findViewById(R.id.station_name) != null)
            ((TextView) getView().findViewById(R.id.station_name)).setText(station);

        this.id = id;

        searchThread();
    }

    private void searchThread() {
        getView().findViewById(R.id.progress).setVisibility(View.VISIBLE);

        String langue = getString(R.string.url_lang);
        if (PreferenceManager.getDefaultSharedPreferences(this.getActivity()).getBoolean(
                "prefnl", false))
            langue = "nl";
        String dateTime = "";
        if (timestamp != 0) {
            String formattedDate = tof.cv.mpp.Utils.Utils.formatDate(new Date(timestamp),
                    "ddMMyy");
            String formattedTime = tof.cv.mpp.Utils.Utils
                    .formatDate(new Date(timestamp), "HHmm");
            dateTime = "&date=" + formattedDate + "&time=" + formattedTime;
        }

        String url = "";
        if (id != null && id.length() > 0)
            url = "https://api.irail.be/v1/liveboard/?id="
                    + id + dateTime
                    + "&format=JSON&fast=true" + "&lang=" + langue + "&alerts=true";
        else
            url = "https://api.irail.be/v1/liveboard/?station="
                    + stationString.replace(" ", "%20") + dateTime
                    + "&format=JSON&fast=true" + "&lang=" + langue + "&alerts=true";

        final String requestUrl = url;
        Ion.with(this).load(requestUrl).userAgent("WazaBe: BeTrains " + BuildConfig.VERSION_NAME + " for Android")
                .asString()
                .setCallback(new FutureCallback<String>() {
                    @Override
                    public void onCompleted(Exception e, String result) {
                        try {
                            currentStation = new Gson().fromJson(result, Station.class);
                        } catch (Exception ex) {
                            FirebaseCrashlytics.getInstance().setCustomKey("failed_url", requestUrl);
                            FirebaseCrashlytics.getInstance().recordException(ex);
                            currentStation = null;
                        }
                        getView().findViewById(R.id.progress).setVisibility(View.INVISIBLE);
                        // if (pd != null)
                        // pd.dismiss();
                        if (swipeContainer != null)
                            swipeContainer.setRefreshing(false);

                        if (currentStation != null)
                            if (currentStation.getStationDepartures() != null) {

                                if (id != null) {
                                    String url = "https://res.cloudinary.com/dywgd02hq/image/upload/"
                                            + currentStation.getStationinfo().getId().replace("BE.NMBS.", "") + ".jpg";
                                    Picasso.get().load(url).error(R.drawable.gare).placeholder(R.drawable.gare).into(t);
                                }

                                stationString = currentStation.getStation();

                                StationInfoAdapter stationInfoAdapter = new StationInfoAdapter(
                                        getActivity(), R.layout.row_info_station,
                                        currentStation.getStationDepartures()
                                                .getStationDeparture());
                                setListAdapter(stationInfoAdapter);
                                setTitle(Utils.formatDate(new Date(timestamp),
                                        "d MMM · HH:mm"));
                            } else {

                                Toast.makeText(getActivity(), R.string.search_no_result,
                                        Toast.LENGTH_LONG).show();
                                setTitle(Utils.formatDate(new Date(timestamp),
                                        "d MMM · HH:mm"));

                            }
                        else {

                            Toast.makeText(getActivity(), R.string.check_connection,
                                    Toast.LENGTH_LONG).show();
                            getActivity().finish();
                        }
                    }
                });

    }

    public void setTitle(String txt) {
        // The station name lives in the hero card; the app bar stays clean.
        getActivity().setTitle("");
        TextView name = getView() != null ? getView().findViewById(R.id.station_name) : null;
        if (name != null)
            name.setText(stationString);
        mTitleText.setText(txt);
    }

    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
        menu.add(Menu.NONE, 2, Menu.NONE, R.string.nav_drawer_chat)
                .setIcon(R.drawable.ic_chat)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);

        menu.add(Menu.NONE, 0, Menu.NONE, R.string.action_add_to_favorites)
                .setIcon(R.drawable.ic_menu_star)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);

        // menu.add(Menu.NONE, 1, Menu.NONE, "Map")
        // .setIcon(android.R.drawable.ic_menu_mapmode)
        // .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case 0:
                if (currentStation != null && currentStation.getStationinfo() != null) {
                    Utils.addAsStarred(currentStation.getStation(), currentStation.getStationinfo().getId(), 1,
                            getActivity());
                    startActivity(new Intent(getActivity(), StarredActivity.class));
                }
                return true;
            case 2:
                openStationChat();
                return true;
            case 1:
                /*
                 * if (currentStation != null) {
                 * Intent i = new Intent(getActivity(), MapStationActivity.class);
                 * i.putExtra("Name", currentStation.getStation());
                 * i.putExtra("lat", currentStation.getStationStationinfo()
                 * .getLocationY());
                 * i.putExtra("lon", currentStation.getStationStationinfo()
                 * .getLocationX());
                 * startActivity(i);
                 * }
                 */
                return true;
            default:
                return super.onOptionsItemSelected(item);
        }
    }

    /** Opens this station's chat room (see {@link ChatRooms}). */
    private void openStationChat() {
        String stationId = id;
        if ((stationId == null || stationId.isEmpty()) && currentStation != null
                && currentStation.getStationinfo() != null)
            stationId = currentStation.getStationinfo().getId();
        if (stationId == null || stationId.isEmpty()) {
            Toast.makeText(getActivity(), R.string.loading, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent i = new Intent(getActivity(), ChatActivity.class);
        i.putExtra(DbAdapterConnection.KEY_NAME, ChatRooms.stationKey(stationId));
        i.putExtra(ChatActivity.EXTRA_TITLE, stationString);
        startActivity(i);
    }

    public void onCreateContextMenu(ContextMenu menu, View v,
            ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);

        AdapterView.AdapterContextMenuInfo info = (AdapterView.AdapterContextMenuInfo) menuInfo;

        Station.StationDeparture clicked = (Station.StationDeparture) getListAdapter().getItem(
                (int) info.id);

        menu.add(0, 0, 0, clicked.getVehicle());
    }

    @Override
    public boolean onContextItemSelected(android.view.MenuItem item) {
        switch (item.getItemId()) {
            case 0:
                AdapterView.AdapterContextMenuInfo menuInfo = (AdapterView.AdapterContextMenuInfo) item
                        .getMenuInfo();
                Station.StationDeparture stop = (Station.StationDeparture) getListAdapter()
                        .getItem((int) menuInfo.id);
                Intent i = new Intent(getActivity(), InfoTrainActivity.class);
                i.putExtra("Name", stop.getVehicle());
                i.putExtra("timestamp", stop.getTime());
                startActivity(i);
                return true;
            default:
                return super.onContextItemSelected(item);
        }

    }

}
