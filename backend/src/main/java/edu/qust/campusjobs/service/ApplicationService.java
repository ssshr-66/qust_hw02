package edu.qust.campusjobs.service;

import edu.qust.campusjobs.AppPrincipal;
import edu.qust.campusjobs.dto.Requests;
import edu.qust.campusjobs.model.Models.Application;
import edu.qust.campusjobs.model.Models.Feedback;
import edu.qust.campusjobs.model.Models.FeedbackSummary;
import edu.qust.campusjobs.model.Models.Message;
import edu.qust.campusjobs.model.Models.Job;
import edu.qust.campusjobs.repository.ApplicationRepository;
import edu.qust.campusjobs.repository.JobRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ApplicationService {
    private final ApplicationRepository applications;
    private final JobRepository jobs;

    public ApplicationService(ApplicationRepository applications, JobRepository jobs) {
        this.applications = applications;
        this.jobs = jobs;
    }

    public Application apply(long jobId, AppPrincipal student) {
        Job job = jobs.findById(jobId).orElseThrow(() -> notFound("兼职不存在"));
        if (!"PUBLISHED".equals(job.status())) throw badRequest("该兼职当前不可申请");
        if (applications.existsForStudentAndJob(jobId, student.id())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "你已经申请过这个兼职");
        }
        return findRequired(applications.create(jobId, student.id()));
    }

    public List<Application> listForStudent(AppPrincipal student) { return applications.findByStudent(student.id()); }
    public List<Application> listAll() { return applications.findAll(); }

    public Application get(long id, AppPrincipal principal) {
        Application application = findRequired(id);
        requireAccess(application, principal);
        return application;
    }

    public Application updateStatus(long id, String value) {
        findRequired(id);
        String status = clean(value).toUpperCase();
        if (!List.of("PENDING", "PROCESSING", "COMPLETED").contains(status)) throw badRequest("申请状态无效");
        applications.updateStatus(id, status);
        return findRequired(id);
    }

    public List<Message> listMessages(long id, AppPrincipal principal) {
        requireAccess(findRequired(id), principal);
        return applications.findMessages(id);
    }

    public Message sendMessage(long id, String value, AppPrincipal sender) {
        requireAccess(findRequired(id), sender);
        String content = clean(value);
        if (content.isBlank() || content.length() > 2000) throw badRequest("消息不能为空且不能超过 2000 个字符");
        return applications.createMessage(id, sender.id(), content);
    }

    public Feedback submitFeedback(long id, Requests.Feedback request, AppPrincipal student) {
        Application application = findRequired(id);
        if (!"STUDENT".equals(student.role()) || application.studentId() != student.id()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权评价此申请");
        }
        if (!"COMPLETED".equals(application.status())) throw badRequest("兼职完成后才能提交评价");
        if (request == null || request.rating() < 1 || request.rating() > 5) throw badRequest("评分需在 1 到 5 之间");
        String content = clean(request.content());
        if (content.isBlank() || content.length() > 2000) throw badRequest("反馈内容不能为空且不能超过 2000 个字符");
        if (applications.hasFeedback(id)) throw new ResponseStatusException(HttpStatus.CONFLICT, "该申请已经评价过");
        return applications.createFeedback(id, student.id(), request.rating(), content);
    }

    public List<FeedbackSummary> listFeedback() { return applications.findFeedback(); }

    private Application findRequired(long id) {
        return applications.findById(id).orElseThrow(() -> notFound("申请不存在"));
    }

    private static void requireAccess(Application application, AppPrincipal principal) {
        if ("STUDENT".equals(principal.role()) && application.studentId() != principal.id()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权查看此申请");
        }
    }

    private static String clean(String value) { return value == null ? "" : value.trim(); }
    private static ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }
}
