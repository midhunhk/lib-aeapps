package com.ae.apps.lib.sample.features.contacts;

import android.Manifest;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AppCompatActivity;

import com.ae.apps.lib.multicontact.PickContacts;
import com.ae.apps.lib.multicontact.PickContactsRequest;
import com.ae.apps.lib.permissions.PermissionRequester;
import com.ae.apps.lib.permissions.PermissionRequesters;
import com.ae.apps.lib.permissions.PermissionResult;
import com.ae.apps.lib.sample.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Opens the library's contact picker with {@link PickContacts} and shows the ids it returns.
 * Picking again starts with the previous selection.
 */
public class MultiContactSampleActivity extends AppCompatActivity {

    // Created before onCreate, as Activity Result launchers must be
    private final PermissionRequester contactsPermission = PermissionRequesters.permissionRequester(
            this, new String[]{Manifest.permission.READ_CONTACTS}, this::onPermissionResult);

    private final ActivityResultLauncher<PickContactsRequest> pickContacts =
            registerForActivityResult(new PickContacts(), this::onContactsPicked);

    private View requestLayout;
    private View contactsLayout;

    private List<String> selectedContactIds = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_multi_contact_sample);

        requestLayout = findViewById(R.id.layout_need_permissions);
        contactsLayout = findViewById(R.id.text_permissions_granted);

        findViewById(R.id.btn_request_permissions).setOnClickListener(view -> contactsPermission.request());
        findViewById(R.id.btn_multi_contact).setOnClickListener(view ->
                pickContacts.launch(new PickContactsRequest(selectedContactIds)));

        showPermissionsRequired(!contactsPermission.isGranted());
    }

    private void onContactsPicked(List<String> contactIds) {
        // Empty when the user went back without confirming
        if (contactIds.isEmpty()) {
            return;
        }
        selectedContactIds = contactIds;
        TextView txtContactIds = findViewById(R.id.txt_contact_ids);
        txtContactIds.setText(TextUtils.join(", ", contactIds));
    }

    private void onPermissionResult(PermissionResult result) {
        showPermissionsRequired(!(result instanceof PermissionResult.Granted));
    }

    private void showPermissionsRequired(boolean required) {
        contactsLayout.setVisibility(required ? View.GONE : View.VISIBLE);
        requestLayout.setVisibility(required ? View.VISIBLE : View.GONE);
    }
}
