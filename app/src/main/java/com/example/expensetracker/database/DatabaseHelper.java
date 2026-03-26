package com.example.expensetracker.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.expensetracker.models.Expense;
import com.example.expensetracker.models.Group;
import com.example.expensetracker.models.Member;
import com.example.expensetracker.models.Settlement;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String TAG = "DatabaseHelper";
    private static final String DATABASE_NAME = "expense_tracker.db";
    private static final int DATABASE_VERSION = 6;

    // Table names
    private static final String TABLE_GROUPS = "groups";
    private static final String TABLE_EXPENSES = "expenses";
    private static final String TABLE_MEMBERS = "members";
    private static final String TABLE_SETTLEMENTS = "settlements";

    // Column names
    private static final String COLUMN_GROUP_ID = "group_id";
    private static final String COLUMN_GROUP_NAME = "group_name";
    private static final String COLUMN_GROUP_DESCRIPTION = "description";
    private static final String COLUMN_CREATED_DATE = "created_date";

    private static final String COLUMN_EXPENSE_ID = "expense_id";
    private static final String COLUMN_EXPENSE_NAME = "expense_name";
    private static final String COLUMN_AMOUNT = "amount";
    private static final String COLUMN_PAYER = "payer";
    private static final String COLUMN_PARTICIPANTS = "participants";
    private static final String COLUMN_DATE = "date";
    private static final String COLUMN_DESCRIPTION = "description";
    private static final String COLUMN_CATEGORY = "category";
    private static final String COLUMN_PARTICIPANT_AMOUNTS = "participant_amounts";
    private static final String COLUMN_LOCATION = "location";
    private static final String COLUMN_LATITUDE = "latitude";
    private static final String COLUMN_LONGITUDE = "longitude";
    private static final String COLUMN_PAYER_ID = "payer_id";
    private static final String COLUMN_PARTICIPANT_IDS = "participant_ids";

    private static final String COLUMN_MEMBER_ID = "member_id";
    private static final String COLUMN_MEMBER_NAME = "member_name";
    private static final String COLUMN_EMAIL = "email";
    private static final String COLUMN_PHONE_NUMBER = "phone_number";
    private static final String COLUMN_TOTAL_OWED = "total_owed";   // Sum of money this member PAID
    private static final String COLUMN_TOTAL_OWING = "total_owing"; // Sum of money that was this member's SHARE
    private static final String COLUMN_BALANCE = "balance";         // Net = Total Owed - Total Owing (Positive = gets back, Negative = owes)

    private static final String COLUMN_SETTLEMENT_ID = "settlement_id";
    private static final String COLUMN_FROM_MEMBER = "from_member";
    private static final String COLUMN_TO_MEMBER = "to_member";
    private static final String COLUMN_FROM_MEMBER_ID = "from_member_id";
    private static final String COLUMN_TO_MEMBER_ID = "to_member_id";
    private static final String COLUMN_SETTLEMENT_AMOUNT = "settlement_amount";
    private static final String COLUMN_IS_SETTLED = "is_settled";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_GROUPS + "(" + COLUMN_GROUP_ID + " INTEGER PRIMARY KEY AUTOINCREMENT," + COLUMN_GROUP_NAME + " TEXT NOT NULL," + COLUMN_GROUP_DESCRIPTION + " TEXT," + COLUMN_CREATED_DATE + " TEXT)");
        db.execSQL("CREATE TABLE " + TABLE_EXPENSES + "(" + COLUMN_EXPENSE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT," + COLUMN_GROUP_ID + " INTEGER NOT NULL," + COLUMN_EXPENSE_NAME + " TEXT NOT NULL," + COLUMN_AMOUNT + " REAL NOT NULL," + COLUMN_PAYER + " TEXT NOT NULL," + COLUMN_PARTICIPANTS + " TEXT NOT NULL," + COLUMN_PARTICIPANT_AMOUNTS + " TEXT," + COLUMN_DATE + " TEXT NOT NULL," + COLUMN_DESCRIPTION + " TEXT," + COLUMN_CATEGORY + " TEXT," + COLUMN_LOCATION + " TEXT," + COLUMN_LATITUDE + " REAL," + COLUMN_LONGITUDE + " REAL," + COLUMN_PAYER_ID + " INTEGER," + COLUMN_PARTICIPANT_IDS + " TEXT)");
        db.execSQL("CREATE TABLE " + TABLE_MEMBERS + "(" + COLUMN_MEMBER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT," + COLUMN_GROUP_ID + " INTEGER NOT NULL," + COLUMN_MEMBER_NAME + " TEXT NOT NULL," + COLUMN_EMAIL + " TEXT," + COLUMN_PHONE_NUMBER + " TEXT," + COLUMN_TOTAL_OWED + " REAL DEFAULT 0," + COLUMN_TOTAL_OWING + " REAL DEFAULT 0," + COLUMN_BALANCE + " REAL DEFAULT 0)");
        db.execSQL("CREATE TABLE " + TABLE_SETTLEMENTS + "(" + COLUMN_SETTLEMENT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT," + COLUMN_GROUP_ID + " INTEGER NOT NULL," + COLUMN_FROM_MEMBER + " TEXT NOT NULL," + COLUMN_TO_MEMBER + " TEXT NOT NULL," + COLUMN_FROM_MEMBER_ID + " INTEGER NOT NULL," + COLUMN_TO_MEMBER_ID + " INTEGER NOT NULL," + COLUMN_SETTLEMENT_AMOUNT + " REAL NOT NULL," + COLUMN_IS_SETTLED + " INTEGER DEFAULT 0)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 4) {
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_SETTLEMENTS);
            db.execSQL("CREATE TABLE " + TABLE_SETTLEMENTS + "(" + COLUMN_SETTLEMENT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT," + COLUMN_GROUP_ID + " INTEGER NOT NULL," + COLUMN_FROM_MEMBER + " TEXT NOT NULL," + COLUMN_TO_MEMBER + " TEXT NOT NULL," + COLUMN_FROM_MEMBER_ID + " INTEGER NOT NULL," + COLUMN_TO_MEMBER_ID + " INTEGER NOT NULL," + COLUMN_SETTLEMENT_AMOUNT + " REAL NOT NULL," + COLUMN_IS_SETTLED + " INTEGER DEFAULT 0)");
        }
        
        if (oldVersion < 5) {
            // Ensure all columns exist in TABLE_EXPENSES
            addColumnIfNotExists(db, TABLE_EXPENSES, COLUMN_PARTICIPANT_AMOUNTS, "TEXT");
            addColumnIfNotExists(db, TABLE_EXPENSES, COLUMN_DESCRIPTION, "TEXT");
            addColumnIfNotExists(db, TABLE_EXPENSES, COLUMN_CATEGORY, "TEXT");
            addColumnIfNotExists(db, TABLE_EXPENSES, COLUMN_LOCATION, "TEXT");
            addColumnIfNotExists(db, TABLE_EXPENSES, COLUMN_LATITUDE, "REAL");
            addColumnIfNotExists(db, TABLE_EXPENSES, COLUMN_LONGITUDE, "REAL");
        }

        if (oldVersion < 6) {
            addColumnIfNotExists(db, TABLE_EXPENSES, COLUMN_PAYER_ID, "INTEGER");
            addColumnIfNotExists(db, TABLE_EXPENSES, COLUMN_PARTICIPANT_IDS, "TEXT");
            migrateToIdBasedExpenses(db);
        }
    }

    private void migrateToIdBasedExpenses(SQLiteDatabase db) {
        // Migration logic to populate payer_id and participant_ids from names
        Cursor expenseCursor = db.query(TABLE_EXPENSES, null, null, null, null, null, null);
        if (expenseCursor.moveToFirst()) {
            do {
                int expenseId = expenseCursor.getInt(expenseCursor.getColumnIndexOrThrow(COLUMN_EXPENSE_ID));
                int groupId = expenseCursor.getInt(expenseCursor.getColumnIndexOrThrow(COLUMN_GROUP_ID));
                String payerName = expenseCursor.getString(expenseCursor.getColumnIndexOrThrow(COLUMN_PAYER));
                String participantNames = expenseCursor.getString(expenseCursor.getColumnIndexOrThrow(COLUMN_PARTICIPANTS));

                // Find Payer ID
                int payerId = -1;
                Cursor memberCursor = db.query(TABLE_MEMBERS, new String[]{COLUMN_MEMBER_ID}, 
                        COLUMN_GROUP_ID + "=? AND " + COLUMN_MEMBER_NAME + "=?", 
                        new String[]{String.valueOf(groupId), payerName}, null, null, null);
                if (memberCursor.moveToFirst()) {
                    payerId = memberCursor.getInt(0);
                }
                memberCursor.close();

                // Find Participant IDs
                List<String> participantIdsList = new ArrayList<>();
                String[] names = participantNames.contains(", ") ? participantNames.split(", ") : participantNames.split(",");
                for (String name : names) {
                    Cursor pCursor = db.query(TABLE_MEMBERS, new String[]{COLUMN_MEMBER_ID}, 
                            COLUMN_GROUP_ID + "=? AND " + COLUMN_MEMBER_NAME + "=?", 
                            new String[]{String.valueOf(groupId), name.trim()}, null, null, null);
                    if (pCursor.moveToFirst()) {
                        participantIdsList.add(String.valueOf(pCursor.getInt(0)));
                    }
                    pCursor.close();
                }
                String participantIds = String.join(", ", participantIdsList);

                // Update expense row
                ContentValues values = new ContentValues();
                if (payerId != -1) values.put(COLUMN_PAYER_ID, payerId);
                values.put(COLUMN_PARTICIPANT_IDS, participantIds);
                db.update(TABLE_EXPENSES, values, COLUMN_EXPENSE_ID + "=?", new String[]{String.valueOf(expenseId)});

            } while (expenseCursor.moveToNext());
        }
        expenseCursor.close();
    }

    private void addColumnIfNotExists(SQLiteDatabase db, String tableName, String columnName, String columnType) {
        try {
            db.execSQL("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + columnType);
        } catch (Exception e) {
            Log.d(TAG, "Column " + columnName + " already exists in " + tableName + " or error: " + e.getMessage());
        }
    }

    private double round(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    public void recalculateAllBalancesForGroup(int groupId) {
        SQLiteDatabase db = this.getWritableDatabase();
        
        // 1. Map to track totals in memory using IDs
        Map<Integer, Double> totalPaidByMember = new HashMap<>(); 
        Map<Integer, Double> totalShareOfMember = new HashMap<>();   
        
        List<Member> members = getMembersForGroup(groupId);
        for (Member m : members) {
            totalPaidByMember.put(m.getMemberId(), 0.0);
            totalShareOfMember.put(m.getMemberId(), 0.0);
        }
 
        // 2. Process each expense
        List<Expense> expenses = getExpensesForGroup(groupId);
        for (Expense e : expenses) {
            int payerId = e.getPayerId();
            double totalAmount = e.getAmount();
            
            // Track how much was paid by whom
            if (totalPaidByMember.containsKey(payerId)) {
                totalPaidByMember.put(payerId, totalPaidByMember.get(payerId) + totalAmount);
            }
 
            // Track share of each participant
            if (e.getParticipantIds() != null && !e.getParticipantIds().isEmpty()) {
                String[] participantIdsArr = e.getParticipantIds().contains(", ") 
                                          ? e.getParticipantIds().split(", ") 
                                          : e.getParticipantIds().split(",");
                String[] customAmounts = (e.getParticipantAmounts() != null && !e.getParticipantAmounts().isEmpty()) 
                                         ? (e.getParticipantAmounts().contains(", ") 
                                            ? e.getParticipantAmounts().split(", ") 
                                            : e.getParticipantAmounts().split(",")) 
                                         : null;
 
                for (int i = 0; i < participantIdsArr.length; i++) {
                    try {
                        int pId = Integer.parseInt(participantIdsArr[i].trim());
                        double share = (customAmounts != null && i < customAmounts.length) 
                                       ? Double.parseDouble(customAmounts[i].trim()) 
                                       : totalAmount / participantIdsArr.length;
                        
                        if (totalShareOfMember.containsKey(pId)) {
                            totalShareOfMember.put(pId, totalShareOfMember.get(pId) + share);
                        }
                    } catch (NumberFormatException ex) {
                        Log.e(TAG, "Error parsing participant ID: " + participantIdsArr[i], ex);
                    }
                }
            } else {
                // Fallback to names if IDs are missing (for safety, though migration should have handled it)
                String payer = e.getPayer();
                String[] participants = e.getParticipants().split(", ");
                String[] customAmounts = (e.getParticipantAmounts() != null && !e.getParticipantAmounts().isEmpty()) 
                                         ? e.getParticipantAmounts().split(", ") : null;
                
                // Track share of each participant via name-to-id lookup
                for (int i = 0; i < participants.length; i++) {
                    String pName = participants[i].trim();
                    double share = (customAmounts != null && i < customAmounts.length) 
                                   ? Double.parseDouble(customAmounts[i]) 
                                   : totalAmount / participants.length;
                    
                    for (Member m : members) {
                        if (m.getMemberName().equalsIgnoreCase(pName)) {
                            totalShareOfMember.put(m.getMemberId(), totalShareOfMember.get(m.getMemberId()) + share);
                            break;
                        }
                    }
                }
            }
        }
 
        // 3. Update database
        for (Member m : members) {
            int id = m.getMemberId();
            double paid = round(totalPaidByMember.containsKey(id) ? totalPaidByMember.get(id) : 0.0);
            double share = round(totalShareOfMember.containsKey(id) ? totalShareOfMember.get(id) : 0.0);
            double balance = round(paid - share); // Positive = they are owed, Negative = they owe
 
            ContentValues values = new ContentValues();
            values.put(COLUMN_TOTAL_OWED, paid);
            values.put(COLUMN_TOTAL_OWING, share);
            values.put(COLUMN_BALANCE, balance);
            db.update(TABLE_MEMBERS, values, COLUMN_MEMBER_ID + "=?", new String[]{String.valueOf(id)});
            Log.d(TAG, m.getMemberName() + " -> Paid: " + paid + ", Share: " + share + ", Net: " + balance);
        }
        db.close();
    }

    public long addGroup(Group group) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_GROUP_NAME, group.getGroupName());
        values.put(COLUMN_GROUP_DESCRIPTION, group.getDescription());
        values.put(COLUMN_CREATED_DATE, group.getCreatedDate());
        long id = db.insert(TABLE_GROUPS, null, values);
        db.close();
        return id;
    }

    public Group getGroup(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_GROUPS, null, COLUMN_GROUP_ID + "=?", new String[]{String.valueOf(id)}, null, null, null);
        Group g = null;
        if (c.moveToFirst()) {
            g = new Group();
            g.setGroupId(c.getInt(c.getColumnIndexOrThrow(COLUMN_GROUP_ID)));
            g.setGroupName(c.getString(c.getColumnIndexOrThrow(COLUMN_GROUP_NAME)));
            g.setDescription(c.getString(c.getColumnIndexOrThrow(COLUMN_GROUP_DESCRIPTION)));
            g.setCreatedDate(c.getString(c.getColumnIndexOrThrow(COLUMN_CREATED_DATE)));
        }
        c.close();
        db.close();
        return g;
    }

    public List<Group> getAllGroups() {
        List<Group> groups = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_GROUPS + " ORDER BY " + COLUMN_CREATED_DATE + " DESC", null);
        if (cursor.moveToFirst()) {
            do {
                Group g = new Group();
                g.setGroupId(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_GROUP_ID)));
                g.setGroupName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GROUP_NAME)));
                g.setDescription(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GROUP_DESCRIPTION)));
                g.setCreatedDate(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CREATED_DATE)));
                g.setTotalExpenses(getTotalExpensesForGroup(g.getGroupId()));
                g.setMemberCount(getMemberCountForGroup(g.getGroupId()));
                groups.add(g);
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return groups;
    }

    public boolean updateGroup(Group group) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_GROUP_NAME, group.getGroupName());
        values.put(COLUMN_GROUP_DESCRIPTION, group.getDescription());
        int result = db.update(TABLE_GROUPS, values, COLUMN_GROUP_ID + "=?", new String[]{String.valueOf(group.getGroupId())});
        db.close();
        return result > 0;
    }

    public boolean deleteGroup(int groupId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_EXPENSES, COLUMN_GROUP_ID + "=?", new String[]{String.valueOf(groupId)});
        db.delete(TABLE_MEMBERS, COLUMN_GROUP_ID + "=?", new String[]{String.valueOf(groupId)});
        db.delete(TABLE_SETTLEMENTS, COLUMN_GROUP_ID + "=?", new String[]{String.valueOf(groupId)});
        int result = db.delete(TABLE_GROUPS, COLUMN_GROUP_ID + "=?", new String[]{String.valueOf(groupId)});
        db.close();
        return result > 0;
    }

    public long addExpense(Expense e) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COLUMN_GROUP_ID, e.getGroupId());
        v.put(COLUMN_EXPENSE_NAME, e.getExpenseName());
        v.put(COLUMN_AMOUNT, e.getAmount());
        v.put(COLUMN_PAYER, e.getPayer());
        v.put(COLUMN_PARTICIPANTS, e.getParticipants());
        v.put(COLUMN_PARTICIPANT_AMOUNTS, e.getParticipantAmounts());
        v.put(COLUMN_DATE, e.getDate());
        v.put(COLUMN_DESCRIPTION, e.getDescription());
        v.put(COLUMN_CATEGORY, e.getCategory());
        v.put(COLUMN_PAYER_ID, e.getPayerId());
        v.put(COLUMN_PARTICIPANT_IDS, e.getParticipantIds());
        long id = db.insert(TABLE_EXPENSES, null, v);
        db.close();
        recalculateAllBalancesForGroup(e.getGroupId());
        return id;
    }

    public List<Expense> getExpensesForGroup(int groupId) {
        List<Expense> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_EXPENSES, null, COLUMN_GROUP_ID + "=?", new String[]{String.valueOf(groupId)}, null, null, COLUMN_DATE + " DESC");
        if (c.moveToFirst()) {
            do {
                Expense e = new Expense();
                e.setExpenseId(c.getInt(c.getColumnIndexOrThrow(COLUMN_EXPENSE_ID)));
                e.setGroupId(c.getInt(c.getColumnIndexOrThrow(COLUMN_GROUP_ID)));
                e.setAmount(c.getDouble(c.getColumnIndexOrThrow(COLUMN_AMOUNT)));
                e.setPayer(c.getString(c.getColumnIndexOrThrow(COLUMN_PAYER)));
                e.setParticipants(c.getString(c.getColumnIndexOrThrow(COLUMN_PARTICIPANTS)));
                e.setParticipantAmounts(c.getString(c.getColumnIndexOrThrow(COLUMN_PARTICIPANT_AMOUNTS)));
                e.setExpenseName(c.getString(c.getColumnIndexOrThrow(COLUMN_EXPENSE_NAME)));
                e.setDate(c.getString(c.getColumnIndexOrThrow(COLUMN_DATE)));
                e.setCategory(c.getString(c.getColumnIndexOrThrow(COLUMN_CATEGORY)));
                e.setDescription(c.getString(c.getColumnIndexOrThrow(COLUMN_DESCRIPTION)));
                e.setPayerId(c.getInt(c.getColumnIndexOrThrow(COLUMN_PAYER_ID)));
                e.setParticipantIds(c.getString(c.getColumnIndexOrThrow(COLUMN_PARTICIPANT_IDS)));
                list.add(e);
            } while (c.moveToNext());
        }
        c.close();
        return list;
    }

    public Expense getExpenseById(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_EXPENSES, null, COLUMN_EXPENSE_ID + "=?", new String[]{String.valueOf(id)}, null, null, null);
        Expense e = null;
        if (c.moveToFirst()) {
            e = new Expense();
            e.setExpenseId(c.getInt(c.getColumnIndexOrThrow(COLUMN_EXPENSE_ID)));
            e.setGroupId(c.getInt(c.getColumnIndexOrThrow(COLUMN_GROUP_ID)));
            e.setAmount(c.getDouble(c.getColumnIndexOrThrow(COLUMN_AMOUNT)));
            e.setPayer(c.getString(c.getColumnIndexOrThrow(COLUMN_PAYER)));
            e.setParticipants(c.getString(c.getColumnIndexOrThrow(COLUMN_PARTICIPANTS)));
            e.setParticipantAmounts(c.getString(c.getColumnIndexOrThrow(COLUMN_PARTICIPANT_AMOUNTS)));
            e.setExpenseName(c.getString(c.getColumnIndexOrThrow(COLUMN_EXPENSE_NAME)));
            e.setDate(c.getString(c.getColumnIndexOrThrow(COLUMN_DATE)));
            e.setCategory(c.getString(c.getColumnIndexOrThrow(COLUMN_CATEGORY)));
            e.setDescription(c.getString(c.getColumnIndexOrThrow(COLUMN_DESCRIPTION)));
            e.setPayerId(c.getInt(c.getColumnIndexOrThrow(COLUMN_PAYER_ID)));
            e.setParticipantIds(c.getString(c.getColumnIndexOrThrow(COLUMN_PARTICIPANT_IDS)));
        }
        c.close();
        db.close();
        return e;
    }

    public double getCategoryTotal(int groupId, String category) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT SUM(" + COLUMN_AMOUNT + ") FROM " + TABLE_EXPENSES + 
                      " WHERE " + COLUMN_GROUP_ID + "=? AND " + COLUMN_CATEGORY + "=?";
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(groupId), category});
        double total = 0;
        if (cursor.moveToFirst()) {
            total = cursor.getDouble(0);
        }
        cursor.close();
        db.close();
        return total;
    }

    public List<String> getCategoriesForGroup(int groupId) {
        List<String> categories = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT DISTINCT " + COLUMN_CATEGORY + " FROM " + TABLE_EXPENSES + 
                      " WHERE " + COLUMN_GROUP_ID + "=? AND " + COLUMN_CATEGORY + " IS NOT NULL";
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(groupId)});
        if (cursor.moveToFirst()) {
            do {
                categories.add(cursor.getString(0));
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return categories;
    }

    public List<Expense> getExpensesByCategory(int groupId, String category) {
        List<Expense> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_EXPENSES, null, COLUMN_GROUP_ID + "=? AND " + COLUMN_CATEGORY + "=?", 
                          new String[]{String.valueOf(groupId), category}, null, null, COLUMN_DATE + " DESC");
        if (c.moveToFirst()) {
            do {
                Expense e = new Expense();
                e.setExpenseId(c.getInt(c.getColumnIndexOrThrow(COLUMN_EXPENSE_ID)));
                e.setAmount(c.getDouble(c.getColumnIndexOrThrow(COLUMN_AMOUNT)));
                e.setPayer(c.getString(c.getColumnIndexOrThrow(COLUMN_PAYER)));
                e.setParticipants(c.getString(c.getColumnIndexOrThrow(COLUMN_PARTICIPANTS)));
                e.setParticipantAmounts(c.getString(c.getColumnIndexOrThrow(COLUMN_PARTICIPANT_AMOUNTS)));
                e.setExpenseName(c.getString(c.getColumnIndexOrThrow(COLUMN_EXPENSE_NAME)));
                e.setDate(c.getString(c.getColumnIndexOrThrow(COLUMN_DATE)));
                e.setCategory(c.getString(c.getColumnIndexOrThrow(COLUMN_CATEGORY)));
                e.setDescription(c.getString(c.getColumnIndexOrThrow(COLUMN_DESCRIPTION)));
                e.setPayerId(c.getInt(c.getColumnIndexOrThrow(COLUMN_PAYER_ID)));
                e.setParticipantIds(c.getString(c.getColumnIndexOrThrow(COLUMN_PARTICIPANT_IDS)));
                list.add(e);
            } while (c.moveToNext());
        }
        c.close();
        db.close();
        return list;
    }

    public int updateExpense(Expense e) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COLUMN_EXPENSE_NAME, e.getExpenseName());
        v.put(COLUMN_AMOUNT, e.getAmount());
        v.put(COLUMN_PAYER, e.getPayer());
        v.put(COLUMN_PARTICIPANTS, e.getParticipants());
        v.put(COLUMN_PARTICIPANT_AMOUNTS, e.getParticipantAmounts());
        v.put(COLUMN_DATE, e.getDate());
        v.put(COLUMN_CATEGORY, e.getCategory());
        v.put(COLUMN_DESCRIPTION, e.getDescription());
        v.put(COLUMN_PAYER_ID, e.getPayerId());
        v.put(COLUMN_PARTICIPANT_IDS, e.getParticipantIds());
        int res = db.update(TABLE_EXPENSES, v, COLUMN_EXPENSE_ID + "=?", new String[]{String.valueOf(e.getExpenseId())});
        db.close();
        recalculateAllBalancesForGroup(e.getGroupId());
        return res;
    }

    public void deleteExpense(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        Cursor c = db.query(TABLE_EXPENSES, new String[]{COLUMN_GROUP_ID}, COLUMN_EXPENSE_ID + "=?", new String[]{String.valueOf(id)}, null, null, null);
        int gid = -1;
        if (c.moveToFirst()) gid = c.getInt(0);
        c.close();
        db.delete(TABLE_EXPENSES, COLUMN_EXPENSE_ID + "=?", new String[]{String.valueOf(id)});
        db.close();
        if (gid != -1) recalculateAllBalancesForGroup(gid);
    }

    public long addMember(Member m) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COLUMN_GROUP_ID, m.getGroupId());
        v.put(COLUMN_MEMBER_NAME, m.getMemberName());
        v.put(COLUMN_EMAIL, m.getEmail());
        v.put(COLUMN_PHONE_NUMBER, m.getPhoneNumber());
        long id = db.insert(TABLE_MEMBERS, null, v);
        db.close();
        return id;
    }

    public boolean updateMember(Member m) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COLUMN_MEMBER_NAME, m.getMemberName());
        v.put(COLUMN_EMAIL, m.getEmail());
        v.put(COLUMN_PHONE_NUMBER, m.getPhoneNumber());
        int res = db.update(TABLE_MEMBERS, v, COLUMN_MEMBER_ID + "=?", new String[]{String.valueOf(m.getMemberId())});
        
        if (res > 0) {
            // Also update the member name in the expenses table for display purposes
            syncMemberNameInExpenses(db, m.getMemberId(), m.getMemberName());
        }
        
        db.close();
        return res > 0;
    }

    private void syncMemberNameInExpenses(SQLiteDatabase db, int memberId, String newName) {
        // 1. Update Payer name
        ContentValues payerValues = new ContentValues();
        payerValues.put(COLUMN_PAYER, newName);
        db.update(TABLE_EXPENSES, payerValues, COLUMN_PAYER_ID + "=?", new String[]{String.valueOf(memberId)});

        // 2. Update Participants name list
        // This is more complex because it's a comma-separated list.
        // We'll iterate through expenses where this member is a participant.
        Cursor c = db.query(TABLE_EXPENSES, new String[]{COLUMN_EXPENSE_ID, COLUMN_PARTICIPANTS, COLUMN_PARTICIPANT_IDS}, 
                COLUMN_PARTICIPANT_IDS + " LIKE ?", new String[]{"%" + memberId + "%"}, null, null, null);
        
        if (c.moveToFirst()) {
            do {
                int expId = c.getInt(0);
                String participants = c.getString(1);
                String participantIds = c.getString(2);
                
                String[] idArray = participantIds.split(", ");
                String[] nameArray = participants.split(", ");
                
                if (idArray.length == nameArray.length) {
                    boolean updated = false;
                    for (int i = 0; i < idArray.length; i++) {
                        if (idArray[i].trim().equals(String.valueOf(memberId))) {
                            nameArray[i] = newName;
                            updated = true;
                        }
                    }
                    
                    if (updated) {
                        ContentValues v = new ContentValues();
                        v.put(COLUMN_PARTICIPANTS, String.join(", ", nameArray));
                        db.update(TABLE_EXPENSES, v, COLUMN_EXPENSE_ID + "=?", new String[]{String.valueOf(expId)});
                    }
                }
            } while (c.moveToNext());
        }
        c.close();
    }

    public boolean deleteMember(int memberId) {
        SQLiteDatabase db = this.getWritableDatabase();
        int result = db.delete(TABLE_MEMBERS, COLUMN_MEMBER_ID + "=?", new String[]{String.valueOf(memberId)});
        db.close();
        return result > 0;
    }

    public List<Member> getMembersForGroup(int gid) {
        List<Member> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_MEMBERS, null, COLUMN_GROUP_ID + "=?", new String[]{String.valueOf(gid)}, null, null, null);
        if (c.moveToFirst()) {
            do {
                Member m = new Member();
                m.setMemberId(c.getInt(c.getColumnIndexOrThrow(COLUMN_MEMBER_ID)));
                m.setMemberName(c.getString(c.getColumnIndexOrThrow(COLUMN_MEMBER_NAME)));
                m.setBalance(c.getDouble(c.getColumnIndexOrThrow(COLUMN_BALANCE)));
                m.setTotalOwed(c.getDouble(c.getColumnIndexOrThrow(COLUMN_TOTAL_OWED)));
                m.setTotalOwing(c.getDouble(c.getColumnIndexOrThrow(COLUMN_TOTAL_OWING)));
                m.setPhoneNumber(c.getString(c.getColumnIndexOrThrow(COLUMN_PHONE_NUMBER)));
                list.add(m);
            } while (c.moveToNext());
        }
        c.close();
        return list;
    }

    private double getTotalExpensesForGroup(int gid) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT SUM(" + COLUMN_AMOUNT + ") FROM " + TABLE_EXPENSES + " WHERE " + COLUMN_GROUP_ID + "=?", new String[]{String.valueOf(gid)});
        double t = 0;
        if (c.moveToFirst()) t = c.getDouble(0);
        c.close();
        return t;
    }

    private int getMemberCountForGroup(int gid) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_MEMBERS + " WHERE " + COLUMN_GROUP_ID + "=?", new String[]{String.valueOf(gid)});
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count;
    }

    public long addSettlement(Settlement s, int gid) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COLUMN_GROUP_ID, gid);
        v.put(COLUMN_FROM_MEMBER, s.getFromMember());
        v.put(COLUMN_TO_MEMBER, s.getToMember());
        v.put(COLUMN_FROM_MEMBER_ID, s.getFromMemberId());
        v.put(COLUMN_TO_MEMBER_ID, s.getToMemberId());
        v.put(COLUMN_SETTLEMENT_AMOUNT, s.getAmount());
        v.put(COLUMN_IS_SETTLED, s.isSettled() ? 1 : 0);
        long id = db.insert(TABLE_SETTLEMENTS, null, v);
        db.close();
        return id;
    }

    public List<Settlement> getSettlementsForGroup(int gid) {
        List<Settlement> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_SETTLEMENTS, null, COLUMN_GROUP_ID + "=?", new String[]{String.valueOf(gid)}, null, null, null);
        if (c.moveToFirst()) {
            do {
                Settlement s = new Settlement();
                s.setGroupId(c.getInt(c.getColumnIndexOrThrow(COLUMN_GROUP_ID)));
                s.setFromMember(c.getString(c.getColumnIndexOrThrow(COLUMN_FROM_MEMBER)));
                s.setToMember(c.getString(c.getColumnIndexOrThrow(COLUMN_TO_MEMBER)));
                s.setAmount(c.getDouble(c.getColumnIndexOrThrow(COLUMN_SETTLEMENT_AMOUNT)));
                s.setSettled(c.getInt(c.getColumnIndexOrThrow(COLUMN_IS_SETTLED)) == 1);
                list.add(s);
            } while (c.moveToNext());
        }
        c.close();
        db.close();
        return list;
    }

    public boolean updateSettlementStatus(int gid, int fromId, int toId, double amt, boolean set) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COLUMN_IS_SETTLED, set ? 1 : 0);
        int res = db.update(TABLE_SETTLEMENTS, v, COLUMN_GROUP_ID + "=? AND " + COLUMN_FROM_MEMBER_ID + "=? AND " + COLUMN_TO_MEMBER_ID + "=?", 
                new String[]{String.valueOf(gid), String.valueOf(fromId), String.valueOf(toId)});
        db.close();
        return res > 0;
    }

    // Overloaded method for backward compatibility if needed, but better to use IDs
    public boolean updateSettlementStatus(int gid, String from, String to, double amt, boolean set) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COLUMN_IS_SETTLED, set ? 1 : 0);
        int res = db.update(TABLE_SETTLEMENTS, v, COLUMN_GROUP_ID + "=? AND " + COLUMN_FROM_MEMBER + "=? AND " + COLUMN_TO_MEMBER + "=?", 
                new String[]{String.valueOf(gid), from, to});
        db.close();
        return res > 0;
    }

    public void clearUnsettledSettlementsForGroup(int gid) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_SETTLEMENTS, COLUMN_GROUP_ID + "=? AND " + COLUMN_IS_SETTLED + "=0", new String[]{String.valueOf(gid)});
        db.close();
    }

    public void clearAllData() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_EXPENSES, null, null);
        db.delete(TABLE_MEMBERS, null, null);
        db.delete(TABLE_GROUPS, null, null);
        db.delete(TABLE_SETTLEMENTS, null, null);
        db.close();
    }

    public List<Member> getAllMembers() {
        List<Member> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_MEMBERS, null, null, null, null, null, null);
        if (c.moveToFirst()) {
            do {
                Member m = new Member();
                m.setMemberId(c.getInt(c.getColumnIndexOrThrow(COLUMN_MEMBER_ID)));
                m.setGroupId(c.getInt(c.getColumnIndexOrThrow(COLUMN_GROUP_ID)));
                m.setMemberName(c.getString(c.getColumnIndexOrThrow(COLUMN_MEMBER_NAME)));
                m.setBalance(c.getDouble(c.getColumnIndexOrThrow(COLUMN_BALANCE)));
                m.setTotalOwed(c.getDouble(c.getColumnIndexOrThrow(COLUMN_TOTAL_OWED)));
                m.setTotalOwing(c.getDouble(c.getColumnIndexOrThrow(COLUMN_TOTAL_OWING)));
                m.setPhoneNumber(c.getString(c.getColumnIndexOrThrow(COLUMN_PHONE_NUMBER)));
                list.add(m);
            } while (c.moveToNext());
        }
        c.close();
        return list;
    }

    public List<Expense> getAllExpenses() {
        List<Expense> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_EXPENSES, null, null, null, null, null, null);
        if (c.moveToFirst()) {
            do {
                Expense e = new Expense();
                e.setExpenseId(c.getInt(c.getColumnIndexOrThrow(COLUMN_EXPENSE_ID)));
                e.setGroupId(c.getInt(c.getColumnIndexOrThrow(COLUMN_GROUP_ID)));
                e.setAmount(c.getDouble(c.getColumnIndexOrThrow(COLUMN_AMOUNT)));
                e.setPayer(c.getString(c.getColumnIndexOrThrow(COLUMN_PAYER)));
                e.setParticipants(c.getString(c.getColumnIndexOrThrow(COLUMN_PARTICIPANTS)));
                e.setParticipantAmounts(c.getString(c.getColumnIndexOrThrow(COLUMN_PARTICIPANT_AMOUNTS)));
                e.setExpenseName(c.getString(c.getColumnIndexOrThrow(COLUMN_EXPENSE_NAME)));
                e.setDate(c.getString(c.getColumnIndexOrThrow(COLUMN_DATE)));
                e.setCategory(c.getString(c.getColumnIndexOrThrow(COLUMN_CATEGORY)));
                e.setDescription(c.getString(c.getColumnIndexOrThrow(COLUMN_DESCRIPTION)));
                list.add(e);
            } while (c.moveToNext());
        }
        c.close();
        return list;
    }

    public List<Settlement> getAllSettlements() {
        List<Settlement> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_SETTLEMENTS, null, null, null, null, null, null);
        if (c.moveToFirst()) {
            do {
                Settlement s = new Settlement();
                s.setGroupId(c.getInt(c.getColumnIndexOrThrow(COLUMN_GROUP_ID)));
                s.setFromMember(c.getString(c.getColumnIndexOrThrow(COLUMN_FROM_MEMBER)));
                s.setToMember(c.getString(c.getColumnIndexOrThrow(COLUMN_TO_MEMBER)));
                s.setFromMemberId(c.getInt(c.getColumnIndexOrThrow(COLUMN_FROM_MEMBER_ID)));
                s.setToMemberId(c.getInt(c.getColumnIndexOrThrow(COLUMN_TO_MEMBER_ID)));
                s.setAmount(c.getDouble(c.getColumnIndexOrThrow(COLUMN_SETTLEMENT_AMOUNT)));
                s.setSettled(c.getInt(c.getColumnIndexOrThrow(COLUMN_IS_SETTLED)) == 1);
                list.add(s);
            } while (c.moveToNext());
        }
        c.close();
        return list;
    }

    public void importGroup(Group g) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COLUMN_GROUP_ID, g.getGroupId());
        v.put(COLUMN_GROUP_NAME, g.getGroupName());
        v.put(COLUMN_GROUP_DESCRIPTION, g.getDescription());
        v.put(COLUMN_CREATED_DATE, g.getCreatedDate());
        db.insertWithOnConflict(TABLE_GROUPS, null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void importMember(Member m) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COLUMN_MEMBER_ID, m.getMemberId());
        v.put(COLUMN_GROUP_ID, m.getGroupId());
        v.put(COLUMN_MEMBER_NAME, m.getMemberName());
        v.put(COLUMN_BALANCE, m.getBalance());
        v.put(COLUMN_TOTAL_OWED, m.getTotalOwed());
        v.put(COLUMN_TOTAL_OWING, m.getTotalOwing());
        v.put(COLUMN_PHONE_NUMBER, m.getPhoneNumber());
        db.insertWithOnConflict(TABLE_MEMBERS, null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void importExpense(Expense e) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COLUMN_EXPENSE_ID, e.getExpenseId());
        v.put(COLUMN_GROUP_ID, e.getGroupId());
        v.put(COLUMN_EXPENSE_NAME, e.getExpenseName());
        v.put(COLUMN_AMOUNT, e.getAmount());
        v.put(COLUMN_PAYER, e.getPayer());
        v.put(COLUMN_PARTICIPANTS, e.getParticipants());
        v.put(COLUMN_PARTICIPANT_AMOUNTS, e.getParticipantAmounts());
        v.put(COLUMN_DATE, e.getDate());
        v.put(COLUMN_DESCRIPTION, e.getDescription());
        v.put(COLUMN_CATEGORY, e.getCategory());
        db.insertWithOnConflict(TABLE_EXPENSES, null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void importSettlement(Settlement s, int groupId) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COLUMN_GROUP_ID, groupId);
        v.put(COLUMN_FROM_MEMBER, s.getFromMember());
        v.put(COLUMN_TO_MEMBER, s.getToMember());
        v.put(COLUMN_FROM_MEMBER_ID, s.getFromMemberId());
        v.put(COLUMN_TO_MEMBER_ID, s.getToMemberId());
        v.put(COLUMN_SETTLEMENT_AMOUNT, s.getAmount());
        v.put(COLUMN_IS_SETTLED, s.isSettled() ? 1 : 0);
        db.insert(TABLE_SETTLEMENTS, null, v);
    }
}
