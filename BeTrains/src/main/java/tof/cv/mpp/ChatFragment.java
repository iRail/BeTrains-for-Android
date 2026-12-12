package tof.cv.mpp;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.firebase.ui.database.FirebaseRecyclerAdapter;
import com.firebase.ui.database.FirebaseRecyclerOptions;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.squareup.picasso.Picasso;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import tof.cv.mpp.Utils.ChatRooms;
import tof.cv.mpp.Utils.DbAdapterConnection;
import tof.cv.mpp.adapter.MessageViewHolder;
import tof.cv.mpp.bo.Message;
import tof.cv.mpp.view.LetterTileProvider;

public class ChatFragment extends Fragment {

    FirebaseRecyclerAdapter<Message, MessageViewHolder> mFirebaseAdapter;
    private TextView mTitleText;
    private FloatingActionButton btnSend;
    private EditText messageTxtField;
    String trainId;
    /** Optional room title (e.g. the station name); falls back to {@link ChatRooms#displayName}. */
    String title;
    DatabaseReference ref;
    Resources res;
    int tileSize;
    RecyclerView mMessageRecyclerView;

    private static final int VIEW_OTHER = 0;
    private static final int VIEW_ME = 1;

    private static final int MENU_FILTER = 0;
    private static final int MENU_PROFILE = 1;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_chat, container, false);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true);
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        mTitleText = getView().findViewById(R.id.pseudo);
        btnSend = getView().findViewById(R.id.send);
        messageTxtField = getView().findViewById(R.id.yourmessage);

        setBtnSendListener();
        mTitleText.setOnClickListener(v -> startActivity(new Intent(getActivity(), ProfileSettingsActivity.class)));
        update();

        boolean isTablet = this.getActivity().getResources().getBoolean(R.bool.tablet_layout);

        try {
            ((AppCompatActivity) getActivity()).getSupportActionBar().setDisplayHomeAsUpEnabled(
                    !isTablet);
            ((AppCompatActivity) getActivity()).getSupportActionBar().setSubtitle(null);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setBtnSendListener() {
        btnSend.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (messageTxtField.getText().toString().isEmpty())
                    Toast.makeText(getActivity(), R.string.chat_send_err_empty, Toast.LENGTH_LONG).show();
                else {
                    postMessage(PreferenceManager.getDefaultSharedPreferences(getActivity()).getString("prefname",
                            "Anonymous"));
                }
            }
        });
    }

    private void postMessage(final String pseudo) {
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String formattedDate = df.format(Calendar.getInstance().getTime());
        String pic = "";
        if (getContext() != null
                && !PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean("hidepic", false))
            pic = PreferenceManager.getDefaultSharedPreferences(getContext()).getString("profilepic", "");

        String user_id = PreferenceManager.getDefaultSharedPreferences(getContext()).getString("prefmail", "");
        boolean donator = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean("donator", false);
        boolean beta = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean("beta", false);

        ref.push().setValue(new Message(pseudo, messageTxtField.getText().toString(), formattedDate, trainId, pic,
                user_id, donator, beta));

        update();
        View view = getActivity().getCurrentFocus();
        if (view != null) {
            InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
        messageTxtField.setText("");
        messageTxtField.clearFocus();
    }

    public void update() {
        if (getActivity() instanceof AppCompatActivity
                && ((AppCompatActivity) getActivity()).getSupportActionBar() != null) {
            if (trainId == null)
                ((AppCompatActivity) getActivity()).getSupportActionBar().setTitle(R.string.activity_label_chat);
            else
                ((AppCompatActivity) getActivity()).getSupportActionBar().setTitle(
                        title != null ? title : ChatRooms.displayName(getContext(), trainId));
        }
        // The Firebase adapter is created once: re-creating it (it used to be rebuilt on
        // every resume / post) left several live listeners feeding the same
        // RecyclerView and crashed with "Inconsistency detected".
        if (mFirebaseAdapter != null || getView() == null)
            return;

        mMessageRecyclerView = (RecyclerView) getView().findViewById(R.id.recyclerview);

        ref = FirebaseDatabase.getInstance().getReference().child("chat").getRef();
        Query ref2 = trainId == null ? ref.limitToLast(99)
                : ref.orderByChild("train_id").equalTo(trainId).limitToLast(99);

        res = getResources();
        tileSize = res.getDimensionPixelSize(R.dimen.letter_tile_size);

        FirebaseRecyclerOptions<Message> options = new FirebaseRecyclerOptions.Builder<Message>()
                .setQuery(ref2, Message.class)
                .build();

        mFirebaseAdapter = new FirebaseRecyclerAdapter<Message, MessageViewHolder>(options) {

            @Override
            public int getItemViewType(int position) {
                Message m = getItem(position);
                String me = PreferenceManager.getDefaultSharedPreferences(getContext()).getString("prefmail", "");
                return (me != null && !me.isEmpty() && me.equals(m.user_id)) ? VIEW_ME : VIEW_OTHER;
            }

            @NonNull
            @Override
            public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                View view = LayoutInflater.from(parent.getContext())
                        .inflate(viewType == VIEW_ME ? R.layout.row_message_me : R.layout.row_message,
                                parent, false);
                return new MessageViewHolder(view);
            }

            @Override
            protected void onBindViewHolder(@NonNull MessageViewHolder viewHolder,
                    int position, @NonNull final Message message) {
                viewHolder.getNickname().setText(message.getUser_name());

                // Animated GIF links are shown inline, the URL is removed from the text.
                viewHolder.image.setVisibility(View.GONE);
                viewHolder.image.setImageDrawable(null);
                if (message.getUser_message() != null && message.getUser_message().contains("http")) {
                    for (String url : extractUrls(message.getUser_message())) {
                        if (url.endsWith(".gif")) {
                            message.setUserMessage(message.getUser_message().replace(url, "").trim());
                            viewHolder.image.setVisibility(View.VISIBLE);
                            Glide.with(viewHolder.image).load(url).into(viewHolder.image);
                            break;
                        }
                    }
                }

                String body = message.getUser_message();
                viewHolder.getMessagebody().setText(body);
                viewHolder.getMessagebody().setVisibility(body == null || body.isEmpty() ? View.GONE : View.VISIBLE);

                String date = message.getEntry_date() != null ? message.getEntry_date() : "";
                viewHolder.getTime().setText(date.contains(":") ? date.substring(0, date.lastIndexOf(":")) : date);

                // Room chip only in the global feed (inside a room it is redundant).
                String room = message.getTrain_id();
                if (trainId == null && room != null && !room.isEmpty()) {
                    viewHolder.getTrainid().setVisibility(View.VISIBLE);
                    viewHolder.getTrainid().setText(ChatRooms.displayName(getContext(), room));
                    viewHolder.getTrainid().setCompoundDrawablesRelativeWithIntrinsicBounds(
                            ChatRooms.isStation(room) ? R.drawable.ic_place_12 : R.drawable.ic_train_12, 0, 0, 0);
                } else {
                    viewHolder.getTrainid().setVisibility(View.GONE);
                }

                viewHolder.beta.setVisibility(message.beta ? View.VISIBLE : View.GONE);
                viewHolder.donator.setVisibility(message.donator ? View.VISIBLE : View.GONE);

                if (message.pic_url != null && message.pic_url.length() > 0)
                    Picasso.get().load(message.pic_url).into(viewHolder.iv);
                else {
                    final LetterTileProvider tileProvider = new LetterTileProvider(getContext());
                    final Bitmap letterTile = tileProvider.getLetterTile(message.getUser_name(), message.getUser_name(),
                            tileSize, tileSize);
                    viewHolder.iv.setImageBitmap(letterTile);
                }

                viewHolder.itemView.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        String key = message.getTrain_id();
                        if (key == null || key.isEmpty())
                            return;
                        if (trainId == null) {
                            // Global feed → open that room.
                            Intent mIntent = new Intent(getContext(), ChatActivity.class);
                            mIntent.putExtra(DbAdapterConnection.KEY_NAME, key);
                            mIntent.putExtra(ChatActivity.EXTRA_TITLE, ChatRooms.displayName(getContext(), key));
                            startActivityForResult(mIntent, 0);
                        } else if (ChatRooms.isStation(key)) {
                            Intent i = new Intent(getActivity(), InfoStationActivity.class);
                            i.putExtra("Name", ChatRooms.displayName(getContext(), key));
                            i.putExtra("ID", "BE.NMBS." + ChatRooms.stationId(key));
                            startActivity(i);
                        } else {
                            Intent i = new Intent(getActivity(), InfoTrainActivity.class);
                            i.putExtra(DbAdapterConnection.KEY_NAME, key);
                            startActivity(i);
                        }
                    }
                });
            }

            @Override
            public void onDataChanged() {
                if (getActivity() == null || getView() == null)
                    return;

                int itemCount = getItemCount();

                TextView messagesEmpty = getView().findViewById(R.id.emptychat);

                if (itemCount > 0 && getActivity() instanceof InfoTrainActivity)
                    ((InfoTrainActivity) getActivity()).setChatBadge(itemCount);
                if (messagesEmpty != null) {
                    messagesEmpty.setVisibility(itemCount > 0 ? View.GONE : View.VISIBLE);
                    messagesEmpty.setText(trainId != null ? R.string.chat_empty_room : R.string.chat_no_message);
                }
                getView().findViewById(R.id.recyclerview).setVisibility(itemCount > 0 ? View.VISIBLE : View.GONE);
                // In a room the composer stays available, so the first message can be posted.
                getView().findViewById(R.id.send_layout).setVisibility(trainId != null ? View.VISIBLE : View.GONE);
            }
        };

        // Chat order: oldest at the top, newest just above the composer.
        LinearLayoutManager mLayoutManager = new LinearLayoutManager(getActivity());
        mLayoutManager.setStackFromEnd(true);
        mMessageRecyclerView.setLayoutManager(mLayoutManager);
        mMessageRecyclerView.setAdapter(mFirebaseAdapter);
        mFirebaseAdapter.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
            @Override
            public void onItemRangeInserted(int positionStart, int itemCount) {
                int last = mFirebaseAdapter.getItemCount() - 1;
                int lastVisible = mLayoutManager.findLastCompletelyVisibleItemPosition();
                // Follow new messages when the user is already at the bottom.
                if (last >= 0 && (lastVisible == RecyclerView.NO_POSITION || lastVisible >= positionStart - 1))
                    mMessageRecyclerView.scrollToPosition(last);
            }
        });
        // Listening is started in onStart() and stopped in onStop() only.
        if (isAdded() && getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))
            mFirebaseAdapter.startListening();
    }

    @Override
    public void onStart() {
        super.onStart();
        if (mFirebaseAdapter != null)
            mFirebaseAdapter.startListening();
    }

    @Override
    public void onStop() {
        super.onStop();
        if (mFirebaseAdapter != null)
            mFirebaseAdapter.stopListening();
    }

    @Override
    public void onDestroyView() {
        // The adapter belongs to this view: drop it so a recreated view gets a fresh one.
        if (mFirebaseAdapter != null) {
            mFirebaseAdapter.stopListening();
            mFirebaseAdapter = null;
        }
        super.onDestroyView();
    }

    public void onResume() {
        super.onResume();

        mTitleText.setText(getString(R.string.chat_posting_as, PreferenceManager.getDefaultSharedPreferences(
                getActivity()).getString("prefname", "Anonymous")));

        View mSendLayout = getView().findViewById(
                R.id.send_layout);

        if (trainId == null) {
            mSendLayout.setVisibility(View.GONE);
        }

        update();
    }

    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
        menu.add(Menu.NONE, MENU_FILTER, Menu.NONE, "Filter")
                .setIcon(R.drawable.ic_menu_search)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);

        menu.add(Menu.NONE, MENU_PROFILE, Menu.NONE, "Profile")
                .setIcon(R.drawable.ic_profile)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == MENU_FILTER) {
            AlertDialog.Builder alert = new AlertDialog.Builder(getActivity());
            alert.setTitle(R.string.chat_action_filter);
            alert.setMessage(R.string.chat_filter_message);

            final EditText input = new EditText(getActivity());
            input.setInputType(InputType.TYPE_CLASS_NUMBER);
            alert.setView(input);

            alert.setPositiveButton(R.string.ok,
                    new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog,
                                int whichButton) {
                            Bundle bundle = new Bundle();
                            bundle.putString(DbAdapterConnection.KEY_NAME,
                                    input.getText().toString());
                            Intent mIntent = new Intent(getActivity(),
                                    ChatActivity.class);
                            mIntent.putExtras(bundle);
                            startActivity(mIntent);
                        }
                    });

            alert.setNegativeButton(R.string.cancel,
                    new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog,
                                int whichButton) {
                        }
                    });

            alert.show();
            return true;
        } else if (item.getItemId() == MENU_PROFILE) {
            startActivity(new Intent(getActivity(), ProfileSettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    public static List<String> extractUrls(String text) {
        List<String> containedUrls = new ArrayList<String>();
        String urlRegex = "((https?|ftp|gopher|telnet|file):((//)|(\\\\))+[\\w\\d:#@%/;$()~_?\\+-=\\\\\\.&]*)";
        Pattern pattern = Pattern.compile(urlRegex, Pattern.CASE_INSENSITIVE);
        Matcher urlMatcher = pattern.matcher(text);

        while (urlMatcher.find()) {
            containedUrls.add(text.substring(urlMatcher.start(0),
                    urlMatcher.end(0)));
        }

        return containedUrls;
    }
}
