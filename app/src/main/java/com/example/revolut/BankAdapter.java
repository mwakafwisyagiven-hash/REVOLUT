package com.example.revolut;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.TextView;

public class BankAdapter extends ArrayAdapter<Bank> {
    private final Context context;
    private final int selectedIndex;
    private final BankSelectionListener listener;

    public interface BankSelectionListener {
        void onBankSelected(Bank bank, int position);
    }

    public BankAdapter(Context context, Bank[] banks, int selectedIndex, BankSelectionListener listener) {
        super(context, R.layout.bank_item, banks);
        this.context = context;
        this.selectedIndex = selectedIndex;
        this.listener = listener;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View row = convertView;
        ViewHolder holder;

        if (row == null) {
            LayoutInflater inflater = LayoutInflater.from(context);
            row = inflater.inflate(R.layout.bank_item, parent, false);
            holder = new ViewHolder();
            holder.icon = row.findViewById(R.id.bank_icon);
            holder.name = row.findViewById(R.id.bank_name);
            holder.radio = row.findViewById(R.id.bank_select);
            row.setTag(holder);
        } else {
            holder = (ViewHolder) row.getTag();
        }

        Bank bank = getItem(position);
        
        if (bank != null) {
            holder.name.setText(bank.name);
            holder.icon.setImageResource(bank.drawableId);
            holder.icon.setColorFilter(context.getResources().getColor(bank.colorId));
            holder.radio.setChecked(position == selectedIndex);

            final int pos = position;
            holder.radio.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onBankSelected(bank, pos);
                }
            });

            row.setOnClickListener(v -> {
                holder.radio.setChecked(true);
                if (listener != null) {
                    listener.onBankSelected(bank, pos);
                }
            });
        }

        return row;
    }

    static class ViewHolder {
        ImageView icon;
        TextView name;
        RadioButton radio;
    }
}
