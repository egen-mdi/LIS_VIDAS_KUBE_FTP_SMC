/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package com.egen.lis.util;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import org.apache.log4j.Logger;

/**
 *
 * @author User
 */
public class DateUtil {

    private static Logger log = Logger.getLogger(DateUtil.class);

    public static Date getDate(String dateString, String dateFormate) {
        try {
            SimpleDateFormat formater = new SimpleDateFormat(dateFormate);
            Date datevalue = formater.parse(dateString);
            return datevalue;
        } catch (Exception e) {
            log.info("Date :" + dateString);
            log.info("Date Format :" + dateFormate);
            return null;
        }
    }

    public static String getDate(Date date, String dateFormate) {
        try {
            DateFormat df = new SimpleDateFormat(dateFormate);
            return df.format(date);
        } catch (Exception e) {
            log.info("Date Format :" + dateFormate);
            return null;
        }
    }
}
