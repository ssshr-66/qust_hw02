package edu.qust.campusjobs.service;

import edu.qust.campusjobs.AppPrincipal;
import edu.qust.campusjobs.dto.Requests;
import edu.qust.campusjobs.model.Models.Job;
import edu.qust.campusjobs.repository.JobRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class JobService {
    private final JobRepository jobs;

    public JobService(JobRepository jobs) { this.jobs = jobs; }

    public List<Job> listPublished() { return jobs.findPublished(); }

    public Job getPublished(long id) {
        Job job = findRequired(id);
        if (!"PUBLISHED".equals(job.status())) throw notFound("兼职不存在或暂未发布");
        return job;
    }

    public List<Job> listAll() { return jobs.findAll(); }

    public Job create(Requests.Job request, AppPrincipal admin) {
        validate(request);
        long id = jobs.create(clean(request.title()), clean(request.description()), clean(request.location()),
                clean(request.workTime()), clean(request.payDescription()), admin.id());
        return findRequired(id);
    }

    public Job update(long id, Requests.Job request) {
        validate(request);
        findRequired(id);
        jobs.update(id, clean(request.title()), clean(request.description()), clean(request.location()),
                clean(request.workTime()), clean(request.payDescription()));
        return findRequired(id);
    }

    public Job updateStatus(long id, String value) {
        findRequired(id);
        String status = clean(value).toUpperCase();
        if (!List.of("DRAFT", "PUBLISHED", "OFFLINE").contains(status)) throw badRequest("兼职状态无效");
        jobs.updateStatus(id, status);
        return findRequired(id);
    }

    private Job findRequired(long id) {
        return jobs.findById(id).orElseThrow(() -> notFound("兼职不存在"));
    }

    private static void validate(Requests.Job request) {
        if (request == null || clean(request.title()).isBlank() || clean(request.description()).isBlank() ||
                clean(request.location()).isBlank() || clean(request.workTime()).isBlank() || clean(request.payDescription()).isBlank()) {
            throw badRequest("兼职名称、内容、地点、时间和薪酬说明不能为空");
        }
        if (request.title().trim().length() > 160 || request.description().trim().length() > 10000 ||
                request.location().trim().length() > 160 || request.workTime().trim().length() > 160 ||
                request.payDescription().trim().length() > 160) throw badRequest("兼职信息超出字段长度限制");
    }

    private static String clean(String value) { return value == null ? "" : value.trim(); }
    private static ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }
}
