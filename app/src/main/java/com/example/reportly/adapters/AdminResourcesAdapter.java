package com.example.reportly.adapters;

import android.content.Context;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import com.example.reportly.R;
import com.example.reportly.models.Resource;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * RecyclerView adapter for displaying resources in the Admin Manage Resources view.
 * Includes options menu for Edit and Delete actions.
 */
public class AdminResourcesAdapter extends RecyclerView.Adapter<AdminResourcesAdapter.ViewHolder> {

    private List<Resource> resourceList;
    private List<Resource> resourceListFull; // For search filtering
    private OnResourceActionListener actionListener;

    public interface OnResourceActionListener {
        void onEditClick(Resource resource);
        void onDeleteClick(Resource resource);
        void onItemClick(Resource resource);
    }

    public AdminResourcesAdapter(List<Resource> resourceList) {
        this.resourceList = resourceList;
        this.resourceListFull = new ArrayList<>(resourceList);
    }

    public void setOnResourceActionListener(OnResourceActionListener listener) {
        this.actionListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_resources_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Resource resource = resourceList.get(position);
        Context context = holder.itemView.getContext();

        // Set title
        holder.tvTitle.setText(resource.getTitle() != null ? resource.getTitle() : "Untitled Resource");

        // Set description (truncated)
        String description = resource.getDescription();
        if (description != null && description.length() > 50) {
            description = description.substring(0, 50) + "...";
        }
        holder.tvDescription.setText(description != null ? description : "");

        // Set date/time
        if (resource.getTimestamp() > 0) {
            String dateString = DateFormat.format("EEE, MMM dd • h:mm a", new Date(resource.getTimestamp())).toString();
            holder.tvDateTime.setText(dateString);
        } else {
            holder.tvDateTime.setText("");
        }

        // Load thumbnail image using Glide
        if (resource.getThumbnailUrl() != null && !resource.getThumbnailUrl().isEmpty()) {
            Glide.with(context)
                    .load(resource.getThumbnailUrl())
                    .apply(new RequestOptions()
                            .placeholder(R.drawable.sample_resource_img)
                            .error(R.drawable.sample_resource_img)
                            .transform(new RoundedCorners(8)))
                    .into(holder.ivThumbnail);
        } else {
            holder.ivThumbnail.setImageResource(R.drawable.sample_resource_img);
        }

        // Options menu button click
        holder.ivOptions.setOnClickListener(v -> {
            showPopupMenu(v, resource);
        });

        // Card click - open for viewing/editing
        holder.itemView.setOnClickListener(v -> {
            if (actionListener != null) {
                actionListener.onItemClick(resource);
            }
        });
    }

    private void showPopupMenu(View anchor, Resource resource) {
        PopupMenu popup = new PopupMenu(anchor.getContext(), anchor);
        popup.getMenuInflater().inflate(R.menu.menu_resource_options, popup.getMenu());
        
        popup.setOnMenuItemClickListener(item -> {
            if (actionListener == null) return false;
            
            int itemId = item.getItemId();
            if (itemId == R.id.action_edit) {
                actionListener.onEditClick(resource);
                return true;
            } else if (itemId == R.id.action_delete) {
                actionListener.onDeleteClick(resource);
                return true;
            }
            return false;
        });
        
        popup.show();
    }

    @Override
    public int getItemCount() {
        return resourceList.size();
    }

    /**
     * Update the full list and refresh display
     */
    public void updateList(List<Resource> newList) {
        this.resourceList = new ArrayList<>(newList);
        this.resourceListFull = new ArrayList<>(newList);
        notifyDataSetChanged();
    }

    /**
     * Filter the list based on search query
     */
    public void filter(String query) {
        resourceList.clear();
        
        if (query == null || query.isEmpty()) {
            resourceList.addAll(resourceListFull);
        } else {
            String lowerQuery = query.toLowerCase().trim();
            for (Resource resource : resourceListFull) {
                if ((resource.getTitle() != null && resource.getTitle().toLowerCase().contains(lowerQuery)) ||
                    (resource.getDescription() != null && resource.getDescription().toLowerCase().contains(lowerQuery))) {
                    resourceList.add(resource);
                }
            }
        }
        
        notifyDataSetChanged();
    }

    /**
     * Remove a resource from the list
     */
    public void removeResource(Resource resource) {
        int position = resourceList.indexOf(resource);
        if (position >= 0) {
            resourceList.remove(position);
            resourceListFull.remove(resource);
            notifyItemRemoved(position);
        }
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivThumbnail, ivOptions;
        TextView tvDateTime, tvTitle, tvDescription;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumbnail = itemView.findViewById(R.id.resource_image);
            ivOptions = itemView.findViewById(R.id.imageView4);
            tvDateTime = itemView.findViewById(R.id.resource_date_time);
            tvTitle = itemView.findViewById(R.id.resource_title);
            tvDescription = itemView.findViewById(R.id.resource_description);
        }
    }
}
