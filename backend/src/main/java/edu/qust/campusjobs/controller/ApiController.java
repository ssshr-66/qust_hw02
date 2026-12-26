package edu.qust.campusjobs.controller;

import edu.qust.campusjobs.dto.Requests;
import edu.qust.campusjobs.model.Models.Application;
import edu.qust.campusjobs.model.Models.Feedback;
import edu.qust.campusjobs.model.Models.FeedbackSummary;
import edu.qust.campusjobs.model.Models.Job;
import edu.qust.campusjobs.model.Models.Message;
import edu.qust.campusjobs.security.CurrentPrincipal;
import edu.qust.campusjobs.service.ApplicationService;
import edu.qust.campusjobs.service.JobService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ApiController {
    private final JobService jobs;
    private final ApplicationService applications;

    public ApiController(JobService jobs, ApplicationService applications) {
        this.jobs = jobs;
        this.applications = applications;
    }

    @GetMapping("/jobs")
    public List<Job> listJobs() { return jobs.listPublished(); }

    @GetMapping("/jobs/{jobId}")
    public Job getJob(@PathVariable long jobId) { return jobs.getPublished(jobId); }

    @GetMapping("/admin/jobs")
    public List<Job> adminJobs() { return jobs.listAll(); }

    @PostMapping("/admin/jobs")
    public Job createJob(@RequestBody Requests.Job request) { return jobs.create(request, CurrentPrincipal.get()); }

    @PutMapping("/admin/jobs/{jobId}")
    public Job updateJob(@PathVariable long jobId, @RequestBody Requests.Job request) { return jobs.update(jobId, request); }

    @PatchMapping("/admin/jobs/{jobId}/status")
    public Job updateJobStatus(@PathVariable long jobId, @RequestBody Requests.Status request) {
        return jobs.updateStatus(jobId, request.status());
    }

    @PostMapping("/jobs/{jobId}/applications")
    public Application apply(@PathVariable long jobId) { return applications.apply(jobId, CurrentPrincipal.get()); }

    @GetMapping("/me/applications")
    public List<Application> myApplications() { return applications.listForStudent(CurrentPrincipal.get()); }

    @GetMapping("/admin/applications")
    public List<Application> adminApplications() { return applications.listAll(); }

    @GetMapping("/applications/{applicationId}")
    public Application getApplication(@PathVariable long applicationId) {
        return applications.get(applicationId, CurrentPrincipal.get());
    }

    @PatchMapping("/admin/applications/{applicationId}/status")
    public Application updateApplicationStatus(@PathVariable long applicationId, @RequestBody Requests.Status request) {
        return applications.updateStatus(applicationId, request.status());
    }

    @GetMapping("/applications/{applicationId}/messages")
    public List<Message> listMessages(@PathVariable long applicationId) {
        return applications.listMessages(applicationId, CurrentPrincipal.get());
    }

    @PostMapping("/applications/{applicationId}/messages")
    public Message sendMessage(@PathVariable long applicationId, @RequestBody Requests.Message request) {
        return applications.sendMessage(applicationId, request.content(), CurrentPrincipal.get());
    }

    @PostMapping("/applications/{applicationId}/feedback")
    public Feedback submitFeedback(@PathVariable long applicationId, @RequestBody Requests.Feedback request) {
        return applications.submitFeedback(applicationId, request, CurrentPrincipal.get());
    }

    @GetMapping("/admin/feedback")
    public List<FeedbackSummary> adminFeedback() { return applications.listFeedback(); }
}
