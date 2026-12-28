package com.diasjoao.metrosultejo.feature.news;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.diasjoao.metrosultejo.R;
import com.squareup.picasso.Picasso;

import java.util.List;

public class NewsAdapter extends RecyclerView.Adapter<NewsAdapter.NewsViewHolder> {

    private static final String TAG = "NewsAdapter";
    private final Context context;
    private final List<News> newsList;
    private final int maxItems;

    public NewsAdapter(Context context, List<News> newsList) {
        this(context, newsList, Integer.MAX_VALUE);
    }

    public NewsAdapter(Context context, List<News> newsList, int maxItems) {
        this.context = context;
        this.newsList = newsList;
        this.maxItems = maxItems;
    }

    @NonNull
    @Override
    public NewsViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_news, parent, false);
        return new NewsViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NewsViewHolder holder, int position) {
        News news = newsList.get(position);

        holder.textViewNewsTitle.setText(news.getTitle());
        holder.textViewNewsDate.setText(news.getDate());

        String imageUrl = news.getImageUrl();
        Picasso.get().cancelRequest(holder.imageViewNews);
        holder.imageViewNews.setImageDrawable(null);
        holder.imageViewNews.setTag(imageUrl);
        holder.imageContainer.setVisibility(imageUrl == null || imageUrl.isEmpty()
                ? View.GONE : View.VISIBLE);
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Picasso.get().load(imageUrl).into(holder.imageViewNews, new com.squareup.picasso.Callback() {
                @Override
                public void onSuccess() {
                }

                @Override
                public void onError(Exception exception) {
                    Log.w(TAG, "Failed to load news thumbnail", exception);
                    if (imageUrl.equals(holder.imageViewNews.getTag())) {
                        holder.imageContainer.setVisibility(View.GONE);
                    }
                }
            });
        }

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, NewsArticleActivity.class);
            intent.putExtra("NEWS_TITLE", news.getTitle());
            intent.putExtra("NEWS_URL", news.getUrl());
            intent.putExtra("NEWS_DETAILS", news.getDetails());
            intent.putExtra("NEWS_IMAGE_URL", news.getImageUrl());
            intent.putExtra("NEWS_DATE", news.getDate());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return Math.min(newsList.size(), maxItems);
    }

    public static class NewsViewHolder extends RecyclerView.ViewHolder {
        ImageView imageViewNews;
        View imageContainer;
        TextView textViewNewsTitle;
        TextView textViewNewsDate;

        public NewsViewHolder(View itemView) {
            super(itemView);
            imageViewNews = itemView.findViewById(R.id.news_image);
            imageContainer = itemView.findViewById(R.id.news_image_container);
            textViewNewsTitle = itemView.findViewById(R.id.news_title);
            textViewNewsDate = itemView.findViewById(R.id.news_date);
        }
    }
}
