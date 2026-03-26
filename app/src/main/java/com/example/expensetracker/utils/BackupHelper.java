package com.example.expensetracker.utils;

import android.content.Context;
import android.net.Uri;
import androidx.core.content.FileProvider;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.models.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class BackupHelper {
    private static final String FILE_NAME = "expense_tracker_backup.json";

    public static Uri exportData(Context context) {
        DatabaseHelper db = new DatabaseHelper(context);
        try {
            JSONObject root = new JSONObject();
            root.put("version", 5);

            // Groups
            JSONArray groupsArray = new JSONArray();
            for (Group g : db.getAllGroups()) {
                JSONObject obj = new JSONObject();
                obj.put("id", g.getGroupId());
                obj.put("name", g.getGroupName());
                obj.put("description", g.getDescription());
                obj.put("created_date", g.getCreatedDate());
                groupsArray.put(obj);
            }
            root.put("groups", groupsArray);

            // Members
            JSONArray membersArray = new JSONArray();
            for (Member m : db.getAllMembers()) {
                JSONObject obj = new JSONObject();
                obj.put("id", m.getMemberId());
                obj.put("group_id", m.getGroupId());
                obj.put("name", m.getMemberName());
                obj.put("balance", m.getBalance());
                obj.put("owed", m.getTotalOwed());
                obj.put("owing", m.getTotalOwing());
                obj.put("phone", m.getPhoneNumber());
                membersArray.put(obj);
            }
            root.put("members", membersArray);

            // Expenses
            JSONArray expensesArray = new JSONArray();
            for (Expense e : db.getAllExpenses()) {
                JSONObject obj = new JSONObject();
                obj.put("id", e.getExpenseId());
                obj.put("group_id", e.getGroupId());
                obj.put("name", e.getExpenseName());
                obj.put("amount", e.getAmount());
                obj.put("payer", e.getPayer());
                obj.put("participants", e.getParticipants());
                obj.put("participant_amounts", e.getParticipantAmounts());
                obj.put("date", e.getDate());
                obj.put("category", e.getCategory());
                obj.put("description", e.getDescription());
                expensesArray.put(obj);
            }
            root.put("expenses", expensesArray);

            // Settlements
            JSONArray settlementsArray = new JSONArray();
            for (Settlement s : db.getAllSettlements()) {
                JSONObject obj = new JSONObject();
                obj.put("group_id", s.getGroupId());
                obj.put("from", s.getFromMember());
                obj.put("to", s.getToMember());
                obj.put("from_id", s.getFromMemberId());
                obj.put("to_id", s.getToMemberId());
                obj.put("amount", s.getAmount());
                obj.put("settled", s.isSettled());
                settlementsArray.put(obj);
            }
            root.put("settlements", settlementsArray);

            File file = new File(context.getCacheDir(), FILE_NAME);
            FileOutputStream fos = new FileOutputStream(file);
            fos.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
            fos.close();

            return FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        } finally {
            db.close();
        }
    }

    public static boolean importData(Context context, String json) {
        DatabaseHelper db = new DatabaseHelper(context);
        try {
            JSONObject root = new JSONObject(json);
            db.clearAllData();

            if (root.has("groups")) {
                JSONArray groups = root.getJSONArray("groups");
                for (int i = 0; i < groups.length(); i++) {
                    JSONObject obj = groups.getJSONObject(i);
                    Group g = new Group();
                    g.setGroupId(obj.getInt("id"));
                    g.setGroupName(obj.getString("name"));
                    g.setDescription(obj.optString("description", ""));
                    g.setCreatedDate(obj.optString("created_date", ""));
                    db.importGroup(g);
                }
            }

            if (root.has("members")) {
                JSONArray members = root.getJSONArray("members");
                for (int i = 0; i < members.length(); i++) {
                    JSONObject obj = members.getJSONObject(i);
                    Member m = new Member();
                    m.setMemberId(obj.getInt("id"));
                    m.setGroupId(obj.getInt("group_id"));
                    m.setMemberName(obj.getString("name"));
                    m.setBalance(obj.getDouble("balance"));
                    m.setTotalOwed(obj.optDouble("owed", 0));
                    m.setTotalOwing(obj.optDouble("owing", 0));
                    m.setPhoneNumber(obj.optString("phone", ""));
                    db.importMember(m);
                }
            }

            if (root.has("expenses")) {
                JSONArray expenses = root.getJSONArray("expenses");
                for (int i = 0; i < expenses.length(); i++) {
                    JSONObject obj = expenses.getJSONObject(i);
                    Expense e = new Expense();
                    e.setExpenseId(obj.getInt("id"));
                    e.setGroupId(obj.getInt("group_id"));
                    e.setExpenseName(obj.getString("name"));
                    e.setAmount(obj.getDouble("amount"));
                    e.setPayer(obj.getString("payer"));
                    e.setParticipants(obj.getString("participants"));
                    e.setParticipantAmounts(obj.optString("participant_amounts", ""));
                    e.setDate(obj.optString("date", ""));
                    e.setCategory(obj.optString("category", "General"));
                    e.setDescription(obj.optString("description", ""));
                    db.importExpense(e);
                }
            }

            if (root.has("settlements")) {
                JSONArray settlements = root.getJSONArray("settlements");
                for (int i = 0; i < settlements.length(); i++) {
                    JSONObject obj = settlements.getJSONObject(i);
                    Settlement s = new Settlement();
                    s.setFromMember(obj.getString("from"));
                    s.setToMember(obj.getString("to"));
                    s.setFromMemberId(obj.getInt("from_id"));
                    s.setToMemberId(obj.getInt("to_id"));
                    s.setAmount(obj.getDouble("amount"));
                    s.setSettled(obj.getBoolean("settled"));
                    db.importSettlement(s, obj.getInt("group_id"));
                }
            }

            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            db.close();
        }
    }
}
