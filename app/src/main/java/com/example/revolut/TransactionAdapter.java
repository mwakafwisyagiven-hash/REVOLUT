package com.example.revolut;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    private final List<TransactionRecord> transactions;

    public TransactionAdapter(List<TransactionRecord> transactions) {
        this.transactions = transactions;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_transaction_report, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TransactionRecord record = transactions.get(position);
        
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault());
        holder.date.setText(sdf.format(new Date(record.timestamp)));

        String to = record.to;
        String displayTitle = to.replace("_", " ");
        int iconRes = R.drawable.ic_money;

        if (to.startsWith("PAYMENT_")) {
            displayTitle = "Malipo: " + to.substring(8).replace("_", " ");
            iconRes = R.drawable.ic_pay_bill;
        } else if (to.startsWith("INSURANCE_")) {
            displayTitle = "Bima: " + to.substring(10).replace("_", " ");
            iconRes = R.drawable.ic_lock;
        } else if (to.startsWith("INVEST_")) {
            displayTitle = "Uwekezaji: " + to.substring(7).replace("_", " ");
            iconRes = R.drawable.ic_commodities;
        } else if (to.startsWith("INTL_")) {
            displayTitle = "Kimataifa: " + to.substring(5).replace("_", " ");
            iconRes = R.drawable.ic_swap_currency;
        } else if (to.startsWith("BANK_")) {
            displayTitle = to.replace("_", " ");
            iconRes = R.drawable.ic_bank;
        } else if (to.equals("DEPOSIT")) {
            displayTitle = "Weka Fedha";
            iconRes = R.drawable.ic_money;
        } else if (to.equals("WITHDRAW")) {
            displayTitle = "Toa Fedha";
            iconRes = R.drawable.ic_money;
        }

        holder.title.setText(displayTitle);
        holder.icon.setImageResource(iconRes);
        
        boolean isIncome = to.equals("DEPOSIT");
        if (isIncome) {
            holder.amountText.setText("+TSh " + String.format(Locale.US, "%,.0f", record.amount));
            holder.amountText.setTextColor(Color.parseColor("#4CAF50"));
        } else {
            holder.amountText.setText("-TSh " + String.format(Locale.US, "%,.0f", record.amount));
            holder.amountText.setTextColor(Color.parseColor("#FF5252"));
        }
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title, date, amountText;
        ImageView icon;

        ViewHolder(View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.text_trans_title);
            date = itemView.findViewById(R.id.text_trans_date);
            amountText = itemView.findViewById(R.id.text_trans_amount);
            icon = itemView.findViewById(R.id.img_trans_icon);
        }
    }
}