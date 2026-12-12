package tof.cv.mpp;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import androidx.fragment.app.ListFragment;
import androidx.appcompat.app.AppCompatActivity;
import android.text.InputType;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;

import tof.cv.mpp.adapter.CompensationAdapter;


public class CompensationFragment extends ListFragment {
    protected static final String TAG = "CompensationFragment";
    CompensationAdapter a;
    private TextView mTitleText;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_compensation, container, false);
    }

    /**
     * Called when the activity is first created.
     */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setHasOptionsMenu(true);


    }


    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
        menu.add(Menu.NONE, 0, Menu.NONE, "Web")
                .setIcon(R.drawable.ic_open_in_new)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case (0):
                String url = getString(R.string.compensation_url);
                Intent i = new Intent(Intent.ACTION_VIEW);
                i.setData(Uri.parse(url));
                startActivity(i);
                return true;
            default:
                return super.onOptionsItemSelected(item);
        }
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        registerForContextMenu(getListView());
        try {
            ((AppCompatActivity)getActivity()).getSupportActionBar().setTitle(R.string.nav_drawer_compensation);
            ((AppCompatActivity) getActivity()).getSupportActionBar().setSubtitle(null);
        } catch (Exception e) {
            e.printStackTrace();
        }

        boolean isTablet = this.getActivity().getResources().getBoolean(R.bool.tablet_layout);

        ((AppCompatActivity) getActivity()).getSupportActionBar().setDisplayHomeAsUpEnabled(
                !isTablet);

        mTitleText = (TextView) getView().findViewById(R.id.title);

    }

    public void onResume() {
        super.onResume();
        updateList();
    }

    public void updateList() {

        String[] f = getActivity().getDir("COMPENSATION", Context.MODE_PRIVATE).list();
        Arrays.sort(f);

        ArrayList<String> arraylist = new ArrayList<String>(Arrays.asList(f));
        a = new CompensationAdapter(getActivity(),
                android.R.layout.simple_list_item_1, arraylist);
        setListAdapter(a);

        if (f.length == 0) {
            WebView mywebview = (WebView) getView().findViewById(android.R.id.empty);
            mywebview.setBackgroundColor(Color.TRANSPARENT);
            String css = "<style>body{font-family:sans-serif;line-height:1.5;padding:8px 8px 24px;color:"
                    + hex(R.attr.colorOnSurface) + "}a{color:" + hex(R.attr.colorPrimary) + "}"
                    + "h1,h2,h3{color:" + hex(R.attr.colorOnSurface) + "}"
                    + "img{max-width:100%;height:auto;border-radius:16px}</style>";
            String data = css + this.getActivity().getString(R.string.compensation_html);
            mywebview.loadDataWithBaseURL("file:///android_asset/", data, "text/html", "UTF-8", null);
            mTitleText.setVisibility(View.GONE);
        } else {
            mTitleText.setVisibility(View.VISIBLE);
            try {
                long elapsed = System.currentTimeMillis() - Long.valueOf(f[0].split(";")[0]);
                mTitleText.setText(getResources().getQuantityString(R.plurals.compensation_days, (int) (elapsed / DateUtils.DAY_IN_MILLIS), (int) (elapsed / DateUtils.DAY_IN_MILLIS)));
                //mTitleText.setText("Retards depuis le: "+Utils.formatDate(new Date(Long.valueOf(f[0].split(";")[0])-4*DateUtils.DAY_IN_MILLIS),"d MMMMM"));

            } catch (Exception e) {
                e.printStackTrace();
            }


        }
    }

    /** "#RRGGBB" of a theme colour, for the guide's CSS. */
    private String hex(int attr) {
        return String.format("#%06X", 0xFFFFFF & MaterialColors.getColor(requireView(), attr));
    }

    @Override
    public void onListItemClick(ListView l, View v, final int position, long id) {
        super.onListItemClick(l, v, position, id);
        final String fileName = getListAdapter().getItem(position).toString();
        final String[] parts = fileName.split(";", -1);
        String[] items = {getString(R.string.compensation_show_info), getString(R.string.compensation_edit_delay),
                getString(R.string.compensation_edit_text), getString(R.string.remove)};
        new MaterialAlertDialogBuilder(requireActivity())
                .setItems(items, (dialog, which) -> {
                    try {
                        switch (which) {
                            case 0:
                                Intent i = new Intent(getActivity(), InfoTrainActivity.class);
                                i.putExtra("FileName", fileName);
                                i.putExtra("Name", parts[parts.length - 1]);
                                startActivity(i);
                                break;
                            case 1:
                                prompt(R.string.compensation_edit_delay, parts[1], InputType.TYPE_CLASS_NUMBER,
                                        value -> rename(fileName, parts[0], value, parts[2], parts[3]));
                                break;
                            case 2:
                                prompt(R.string.compensation_edit_text, parts[2],
                                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
                                        value -> rename(fileName, parts[0], parts[1], value, parts[3]));
                                break;
                            case 3:
                                new File(compensationDir(), fileName).delete();
                                updateList();
                                break;
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                })
                .show();
    }

    private interface ValueCallback {
        void onValue(String value);
    }

    /** Text prompt in a Material dialog. */
    private void prompt(int title, String initial, int inputType, ValueCallback callback) {
        View content = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_text, null);
        EditText input = content.findViewById(R.id.edit);
        input.setInputType(inputType);
        input.setText(initial);
        new MaterialAlertDialogBuilder(requireActivity())
                .setTitle(title)
                .setView(content)
                .setPositiveButton(R.string.ok, (d, w) -> callback.onValue(input.getText().toString()))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** Records are stored as file names: "date;delay;text;id" (';' is the separator). */
    private void rename(String fileName, String date, String delay, String text, String id) {
        File from = new File(compensationDir(), fileName);
        File to = new File(compensationDir(), date + ";" + delay.replaceAll(";", ",") + ";"
                + text.replaceAll(";", ",") + ";" + id);
        from.renameTo(to);
        updateList();
    }

    private File compensationDir() {
        return requireActivity().getDir("COMPENSATION", Context.MODE_PRIVATE);
    }

}
