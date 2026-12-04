package com.mojahid.to_let.data.remote.dto;

import java.util.Collections;
import java.util.List;

public class LandlordDashboardDto {
    private String currency;
    private int totalFlats;
    private int rentedFlats;
    private int vacantFlats;
    private double occupancyRate;
    private Arrears arrears;
    private List<VacantFlat> vacantFlatList;
    private int leasesEndingIn60Days;
    private List<LeaseEnding> leasesEnding;
    private MonthAmount incomeThisMonth;
    private List<MonthAmount> incomeTrend;

    public String getCurrency() {
        return currency;
    }

    public int getTotalFlats() {
        return totalFlats;
    }

    public int getRentedFlats() {
        return rentedFlats;
    }

    public int getVacantFlats() {
        return vacantFlats;
    }

    public double getOccupancyRate() {
        return occupancyRate;
    }

    public Arrears getArrears() {
        return arrears;
    }

    public List<VacantFlat> getVacantFlatList() {
        return vacantFlatList != null ? vacantFlatList : Collections.emptyList();
    }

    public int getLeasesEndingIn60Days() {
        return leasesEndingIn60Days;
    }

    public List<LeaseEnding> getLeasesEnding() {
        return leasesEnding != null ? leasesEnding : Collections.emptyList();
    }

    public MonthAmount getIncomeThisMonth() {
        return incomeThisMonth;
    }

    public List<MonthAmount> getIncomeTrend() {
        return incomeTrend != null ? incomeTrend : Collections.emptyList();
    }

    public static class Arrears {
        private int count;
        private double amount;
        private List<ArrearBill> bills;

        public int getCount() {
            return count;
        }

        public double getAmount() {
            return amount;
        }

        public List<ArrearBill> getBills() {
            return bills != null ? bills : Collections.emptyList();
        }
    }

    public static class ArrearBill {
        private String billId;
        private String propertyTitle;
        private String flatNumber;
        private String tenant;
        private String billingMonth;
        private String dueDate;
        private double owed;

        public String getPropertyTitle() {
            return propertyTitle;
        }

        public String getFlatNumber() {
            return flatNumber;
        }

        public String getTenant() {
            return tenant;
        }

        public String getBillingMonth() {
            return billingMonth;
        }

        public String getDueDate() {
            return dueDate;
        }

        public double getOwed() {
            return owed;
        }
    }

    public static class VacantFlat {
        private String flatId;
        private String propertyTitle;
        private String flatNumber;
        private String vacantSince;
        private int vacantDays;

        public String getPropertyTitle() {
            return propertyTitle;
        }

        public String getFlatNumber() {
            return flatNumber;
        }

        public int getVacantDays() {
            return vacantDays;
        }
    }

    public static class LeaseEnding {
        private String bookingId;
        private String propertyTitle;
        private String flatNumber;
        private String tenant;
        private String endDate;

        public String getPropertyTitle() {
            return propertyTitle;
        }

        public String getFlatNumber() {
            return flatNumber;
        }

        public String getTenant() {
            return tenant;
        }

        public String getEndDate() {
            return endDate;
        }
    }

    public static class MonthAmount {
        private String month;
        private double amount;

        public String getMonth() {
            return month;
        }

        public double getAmount() {
            return amount;
        }
    }
}
