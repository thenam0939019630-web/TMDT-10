package com.group4.ecommerceplatform.support;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/staff/stats")
public class SupportReport {
    private final JdbcTemplate db;

    @GetMapping
    String stats(@RequestParam(defaultValue="month") String period,
                 @RequestParam(required=false) LocalDate date, Model model) {
        LocalDate day=date==null?LocalDate.now():date;
        LocalDate start=switch(period) {
            case "day" -> day;
            case "week" -> day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case "month" -> day.withDayOfMonth(1);
            default -> throw new IllegalArgumentException();
        };
        LocalDate end=switch(period) {
            case "day" -> start.plusDays(1);
            case "week" -> start.plusWeeks(1);
            default -> start.plusMonths(1);
        };
        model.addAttribute("day",day);
        model.addAttribute("period",period);
        model.addAttribute("range",start+" — "+end.minusDays(1));
        model.addAttribute("team",db.queryForMap("""
            SELECT COUNT(*) total,COUNT(CASE WHEN is_active=TRUE THEN 1 END) enabled FROM users WHERE role='STAFF'
            """));
        model.addAttribute("threads",db.queryForMap("""
            SELECT COUNT(*) total,COUNT(CASE WHEN status='OPEN' THEN 1 END) waiting,
                COUNT(CASE WHEN status='IN_PROGRESS' THEN 1 END) working,
                COUNT(CASE WHEN status='CLOSED' THEN 1 END) completed FROM support_conversations
            """));
        model.addAttribute("summary",db.queryForMap("""
            SELECT COUNT(handling_seconds) completed, AVG(CAST(response_seconds AS DECIMAL(18,2))) response_avg,
            AVG(CAST(handling_seconds AS DECIMAL(18,2))) handling_avg FROM support_events
            WHERE created_at>=? AND created_at<?
            """,start.atStartOfDay(),end.atStartOfDay()));
        model.addAttribute("agents",db.queryForList("""
            SELECT u.id,u.full_name,COUNT(e.handling_seconds) completed,
              COUNT(DISTINCT e.conversation_id) threads_count,
              AVG(CAST(e.response_seconds AS DECIMAL(18,2))) response_avg,
              AVG(CAST(e.handling_seconds AS DECIMAL(18,2))) handling_avg
            FROM users u LEFT JOIN support_events e ON
              ((e.action_name='REPLY' AND e.actor_id=u.id) OR (e.action_name IN ('CLOSE','ASSIGN') AND e.owner_id=u.id))
              AND e.created_at>=? AND e.created_at<?
            WHERE u.role='STAFF' GROUP BY u.id,u.full_name ORDER BY completed DESC,u.id
            """,start.atStartOfDay(),end.atStartOfDay()));
        return "admin/pages/support-report";
    }
}
