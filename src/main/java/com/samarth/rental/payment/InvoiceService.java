package com.samarth.rental.payment;

import com.samarth.rental.booking.Booking;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

@Service
public class InvoiceService {
 public byte[] create(Booking booking,Payment payment){
  try{
   ByteArrayOutputStream output=new ByteArrayOutputStream();
   Document document=new Document(PageSize.A4);
   PdfWriter.getInstance(document,output);
   document.open();
   document.add(new Paragraph("ROADREADY",FontFactory.getFont(FontFactory.HELVETICA_BOLD,22)));
   document.add(new Paragraph("VEHICLE RENTAL - PAYMENT INVOICE"));
   document.add(new Paragraph(" "));
   document.add(new Paragraph("Invoice: RR-"+booking.getBookingReference()));
   document.add(new Paragraph("Booking reference: "+booking.getBookingReference()));
   document.add(new Paragraph("Payment ID: "+payment.getProviderPaymentId()));
   document.add(new Paragraph("Customer: "+booking.getUser().getFullName()+" ("+booking.getUser().getEmail()+")"));
   document.add(new Paragraph("Vehicle: "+booking.getVehicle().getMake()+" "+booking.getVehicle().getModel()));
   document.add(new Paragraph("Registration: "+booking.getVehicle().getRegistrationNumber()));
   document.add(new Paragraph("Rental period: "+booking.getStartDate().format(DateTimeFormatter.ISO_DATE)+" to "+booking.getEndDate().format(DateTimeFormatter.ISO_DATE)));
   document.add(new Paragraph("Rental days: "+java.time.temporal.ChronoUnit.DAYS.between(booking.getStartDate(),booking.getEndDate())));
   document.add(new Paragraph("Amount paid: INR "+payment.getAmount().toPlainString()));
   document.add(new Paragraph("Payment status: PAID"));
   document.add(new Paragraph(" "));
   document.add(new Paragraph("Thank you for choosing RoadReady."));
   document.close();
   return output.toByteArray();
  }catch(Exception ex){throw new IllegalStateException("Could not generate invoice",ex);}
 }
}
