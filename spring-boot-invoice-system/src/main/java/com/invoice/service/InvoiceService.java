package com.invoice.service;

import com.invoice.dto.request.GeneratedInvoiceRequest;
import com.invoice.dto.request.UploadedInvoiceRequest;
import com.invoice.dto.response.InvoiceResponse;
import com.invoice.entity.ExpenseType;
import com.invoice.entity.Invoice;
import com.invoice.enums.InvoiceType;
import com.invoice.exception.BadRequestException;
import com.invoice.exception.ResourceNotFoundException;
import com.invoice.exception.UnauthorizedException;
import com.invoice.repository.ExpenseTypeRepository;
import com.invoice.repository.InvoiceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Invoice Service
 * Handles CRUD operations for both generated and uploaded invoices.
 */
@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final ExpenseTypeRepository expenseTypeRepository;
    private final PdfGeneratorService pdfGeneratorService;

    @Value("${file.upload-dir}")
    private String uploadDir;

    // ======================== GENERATED INVOICES ========================

    /**
     * Create a generated invoice
     */
    @Transactional
    public InvoiceResponse createGenerated(Long userId, GeneratedInvoiceRequest request) {
        // Validate expense type belongs to user
        ExpenseType expenseType = validateExpenseTypeForUser(request.getExpenseTypeId(), userId);

        // Calculate total amount
        BigDecimal totalAmount = calculateTotalAmount(
                request.getAmount(),
                request.getTax(),
                request.getDiscount()
        );

        // Build invoice entity
        Invoice invoice = Invoice.builder()
                .name(request.getName().trim())
                .invoiceNumber(request.getInvoiceNumber())
                .amount(request.getAmount())
                .invoiceDate(request.getInvoiceDate())
                .dueDate(request.getDueDate())
                .description(request.getDescription())
                .invoiceType(InvoiceType.GENERATED)
                .paymentStatus(request.getPaymentStatus())
                .transactionType(request.getTransactionType())
                .isDraft(request.isDraft())
                .expenseType(expenseType)
                .customerName(request.getCustomerName())
                .customerAddress(request.getCustomerAddress())
                .itemsJson(request.getItemsJson())
                .tax(request.getTax())
                .discount(request.getDiscount())
                .totalAmount(totalAmount)
                .build();

        invoice = invoiceRepository.save(invoice);

        // Generate PDF if not a draft
        if (!request.isDraft()) {
            String pdfPath = pdfGeneratorService.generateInvoicePdf(invoice);
            invoice.setFilePath(pdfPath);
            invoice.setFileType("pdf");
            invoice = invoiceRepository.save(invoice);
        }

        return InvoiceResponse.fromEntity(invoice);
    }

    /**
     * Update generated invoice
     */
    @Transactional
    public InvoiceResponse updateGenerated(Long userId, Long id, GeneratedInvoiceRequest request) {
        Invoice invoice = findByIdAndValidateUser(id, userId);

        // Ensure it's a generated invoice
        if (invoice.getInvoiceType() != InvoiceType.GENERATED) {
            throw new BadRequestException("This is not a generated invoice");
        }

        // Update expense type if changed
        if (!invoice.getExpenseType().getId().equals(request.getExpenseTypeId())) {
            ExpenseType expenseType = validateExpenseTypeForUser(request.getExpenseTypeId(), userId);
            invoice.setExpenseType(expenseType);
        }

        // Calculate total amount
        BigDecimal totalAmount = calculateTotalAmount(
                request.getAmount(),
                request.getTax(),
                request.getDiscount()
        );

        // Update fields
        invoice.setName(request.getName().trim());
        invoice.setInvoiceNumber(request.getInvoiceNumber());
        invoice.setAmount(request.getAmount());
        invoice.setInvoiceDate(request.getInvoiceDate());
        invoice.setDueDate(request.getDueDate());
        invoice.setDescription(request.getDescription());
        invoice.setPaymentStatus(request.getPaymentStatus());
        invoice.setTransactionType(request.getTransactionType());
        invoice.setDraft(request.isDraft());
        invoice.setCustomerName(request.getCustomerName());
        invoice.setCustomerAddress(request.getCustomerAddress());
        invoice.setItemsJson(request.getItemsJson());
        invoice.setTax(request.getTax());
        invoice.setDiscount(request.getDiscount());
        invoice.setTotalAmount(totalAmount);

        // Regenerate PDF if not a draft
        if (!request.isDraft()) {
            String pdfPath = pdfGeneratorService.generateInvoicePdf(invoice);
            invoice.setFilePath(pdfPath);
            invoice.setFileType("pdf");
        }

        invoice = invoiceRepository.save(invoice);
        return InvoiceResponse.fromEntity(invoice);
    }

    // ======================== UPLOADED INVOICES ========================

    /**
     * Upload an invoice file
     */
    @Transactional
    public InvoiceResponse uploadInvoice(Long userId, MultipartFile file, UploadedInvoiceRequest request) {
        // Validate expense type belongs to user
        ExpenseType expenseType = validateExpenseTypeForUser(request.getExpenseTypeId(), userId);

        // Validate file
        if (file.isEmpty()) {
            throw new BadRequestException("File is required");
        }

        // Get original filename and extension
        String originalFileName = file.getOriginalFilename();
        String fileExtension = getFileExtension(originalFileName);

        // Validate file type
        if (!isValidFileType(fileExtension)) {
            throw new BadRequestException("Invalid file type. Allowed: pdf, jpg, jpeg, png");
        }

        // Generate unique filename
        String uniqueFileName = UUID.randomUUID().toString() + "." + fileExtension;
        String filePath = saveFile(file, "uploaded", uniqueFileName);

        // Use file name as invoice name if not provided
        String invoiceName = request.getName();
        if (invoiceName == null || invoiceName.trim().isEmpty()) {
            invoiceName = originalFileName != null ? 
                    originalFileName.replaceFirst("[.][^.]+$", "") : "Uploaded Invoice";
        }

        // Build invoice entity
        Invoice invoice = Invoice.builder()
                .name(invoiceName.trim())
                .amount(request.getAmount())
                .description(request.getDescription())
                .invoiceType(InvoiceType.UPLOADED)
                .paymentStatus(request.getPaymentStatus())
                .transactionType(request.getTransactionType())
                .expenseType(expenseType)
                .filePath(filePath)
                .originalFileName(originalFileName)
                .fileType(fileExtension)
                .totalAmount(request.getAmount())
                .build();

        invoice = invoiceRepository.save(invoice);
        return InvoiceResponse.fromEntity(invoice);
    }

    // ======================== COMMON OPERATIONS ========================

    /**
     * Get all invoices for a user
     */
    public List<InvoiceResponse> getAllByUser(Long userId) {
        return invoiceRepository.findAllByUserId(userId)
                .stream()
                .map(InvoiceResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get invoices by type (GENERATED or UPLOADED)
     */
    public List<InvoiceResponse> getByType(Long userId, InvoiceType invoiceType) {
        return invoiceRepository.findByUserIdAndInvoiceType(userId, invoiceType)
                .stream()
                .map(InvoiceResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get invoice by ID
     */
    public InvoiceResponse getById(Long userId, Long id) {
        Invoice invoice = findByIdAndValidateUser(id, userId);
        return InvoiceResponse.fromEntity(invoice);
    }

    /**
     * Delete invoice (soft delete)
     */
    @Transactional
    public void delete(Long userId, Long id) {
        Invoice invoice = findByIdAndValidateUser(id, userId);
        invoice.setDeleted(true);
        invoiceRepository.save(invoice);
    }

    /**
     * Get file path for preview
     */
    public Path getFilePath(Long userId, Long id) {
        Invoice invoice = findByIdAndValidateUser(id, userId);
        
        if (invoice.getFilePath() == null) {
            throw new BadRequestException("No file available for this invoice");
        }

        return Paths.get(invoice.getFilePath());
    }

    // ======================== HELPER METHODS ========================

    /**
     * Validate expense type belongs to user
     */
    private ExpenseType validateExpenseTypeForUser(Long expenseTypeId, Long userId) {
        ExpenseType expenseType = expenseTypeRepository.findByIdAndDeletedFalse(expenseTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense type", "id", expenseTypeId));

        if (!expenseType.getCostCenter().getUser().getId().equals(userId)) {
            throw new UnauthorizedException("You don't have access to this expense type");
        }

        if (expenseType.getCostCenter().isDeleted()) {
            throw new BadRequestException("Cost center is deleted");
        }

        return expenseType;
    }

    /**
     * Find invoice and validate user access
     */
    private Invoice findByIdAndValidateUser(Long id, Long userId) {
        Invoice invoice = invoiceRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", "id", id));

        if (!invoice.getExpenseType().getCostCenter().getUser().getId().equals(userId)) {
            throw new UnauthorizedException("You don't have access to this invoice");
        }

        return invoice;
    }

    /**
     * Calculate total amount (amount + tax - discount)
     */
    private BigDecimal calculateTotalAmount(BigDecimal amount, BigDecimal tax, BigDecimal discount) {
        BigDecimal total = amount != null ? amount : BigDecimal.ZERO;
        
        if (tax != null) {
            total = total.add(tax);
        }
        if (discount != null) {
            total = total.subtract(discount);
        }
        
        return total;
    }

    /**
     * Save uploaded file to disk
     */
    private String saveFile(MultipartFile file, String subDir, String fileName) {
        try {
            Path dirPath = Paths.get(uploadDir, subDir);
            if (!Files.exists(dirPath)) {
                Files.createDirectories(dirPath);
            }

            Path filePath = dirPath.resolve(fileName);
            Files.copy(file.getInputStream(), filePath);
            
            return filePath.toString();
        } catch (IOException e) {
            throw new BadRequestException("Failed to save file: " + e.getMessage());
        }
    }

    /**
     * Get file extension from filename
     */
    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
    }

    /**
     * Check if file type is allowed
     */
    private boolean isValidFileType(String extension) {
        return List.of("pdf", "jpg", "jpeg", "png").contains(extension.toLowerCase());
    }
}
