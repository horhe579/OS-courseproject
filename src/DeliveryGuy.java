public class DeliveryGuy implements Runnable {

    private final int startHouseNumber;
    private final int endHouseNumber;
    private final SharedResultCollector deliveryHq; // Speedy, eCont...

    public DeliveryGuy(int startHouseNumber, int endHouseNumber, SharedResultCollector deliveryHq) {
        this.startHouseNumber = startHouseNumber;
        this.endHouseNumber = endHouseNumber;
        this.deliveryHq = deliveryHq;
    }

    @Override
    public void run() {
        earnDailyWage();
    }

    private void earnDailyWage()
    {
        double dailyDeliveryFees = 0;
        for (int i = startHouseNumber; i < endHouseNumber; i++) {

            dailyDeliveryFees += deliverPackage(i);
        }
        deliveryHq.add((long) dailyDeliveryFees);
    }

    private double deliverPackage(int houseNumber)
    {
        // returns collected delivery fee for the house
        return Math.sqrt(houseNumber) * Math.log1p(houseNumber);
    }
}
