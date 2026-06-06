package com.example.reportly.adapters;

import android.content.Context;
import android.content.Intent;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import com.example.reportly.R;
import com.example.reportly.citizen.CitizenResourcesDetails;
import com.example.reportly.models.Resource;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * RecyclerView adapter for displaying resources in the Citizen Resource Hub.
 * This is a read-only view with share functionality.
 */
public class CitizenResourcesAdapter extends RecyclerView.Adapter<CitizenResourcesAdapter.ViewHolder> {

    private List<Resource> resourceList;
    private List<Resource> resourceListFull; // For search filtering
    private OnShareClickListener shareClickListener;

    public interface OnShareClickListener {
        void onShareClick(Resource resource);
    }

    public CitizenResourcesAdapter(List<Resource> resourceList) {
        this.resourceList = resourceList;
        this.resourceListFull = new ArrayList<>(resourceList);
    }

    public void setOnShareClickListener(OnShareClickListener listener) {
        this.shareClickListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_citizen_resources_card, parent, false);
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

        // Share button click
        holder.ivShare.setOnClickListener(v -> {
            if (shareClickListener != null) {
                shareClickListener.onShareClick(resource);
            }
        });

        // Card click - open details
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, CitizenResourcesDetails.class);
            intent.putExtra("RESOURCE_DATA", resource);
            context.startActivity(intent);
        });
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

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivThumbnail, ivShare;
        TextView tvDateTime, tvTitle, tvDescription;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumbnail = itemView.findViewById(R.id.resource_image);
            ivShare = itemView.findViewById(R.id.imageView4);
            tvDateTime = itemView.findViewById(R.id.resource_date_time);
            tvTitle = itemView.findViewById(R.id.resource_title);
            tvDescription = itemView.findViewById(R.id.resource_description);
        }
    }
}
