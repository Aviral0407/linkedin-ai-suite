const express = require('express');
const cors = require('cors');
const { chromium } = require('playwright');

const app = express();
app.use(cors());
app.use(express.json());

// Login helper function
async function linkedinLogin(page, email, password) {
    console.log('🔐 Logging into LinkedIn...');
    await page.goto('https://www.linkedin.com/login', { waitUntil: 'domcontentloaded', timeout: 30000 });
    await page.waitForTimeout(3000);

    // Try multiple selectors for username
    let usernameField = await page.$('#username');
    if (!usernameField) usernameField = await page.$('input[name="session_key"]');
    if (!usernameField) usernameField = await page.$('input[type="email"]');

    if (!usernameField) {
        throw new Error('LinkedIn login page not loaded. Check internet connection and try again!');
    }

    await usernameField.fill(email);
    await page.waitForTimeout(1500);

    // Try multiple selectors for password
    let passwordField = await page.$('#password');
    if (!passwordField) passwordField = await page.$('input[name="session_password"]');
    if (!passwordField) passwordField = await page.$('input[type="password"]');

    await passwordField.fill(password);
    await page.waitForTimeout(1500);
    await page.click('button[type="submit"]');
    await page.waitForTimeout(8000);

    // CAPTCHA check
    if (page.url().includes('checkpoint') || page.url().includes('challenge')) {
        console.log('⚠️ CAPTCHA — waiting 30s for manual solve...');
        await page.waitForTimeout(30000);
    }

    // Login failed check
    if (page.url().includes('login')) {
        throw new Error('Login failed! Make sure you use LinkedIn email/password (not Google login). Go to LinkedIn Settings → Sign in & Security → Add email & password first.');
    }

    console.log('✅ Logged in! URL: ' + page.url());
    return true;
}

// LinkedIn Auto Apply
app.post('/apply', async (req, res) => {
    const { email, password, jobUrl, jobTitle, companyName } = req.body;

    if (!email || !password || !jobUrl) {
        return res.status(400).json({ error: 'email, password, jobUrl required' });
    }

    const browser = await chromium.launch({ headless: false, slowMo: 100 });
    const context = await browser.newContext({
        userAgent: 'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36'
    });
    const page = await context.newPage();

    try {
        await linkedinLogin(page, email, password);

        console.log('🔍 Opening job...');
        await page.goto(jobUrl, { waitUntil: 'domcontentloaded' });
        await page.waitForTimeout(3000);

        // Get job details
        let finalJobTitle = jobTitle || 'Unknown Job';
        let finalCompany = companyName || 'Unknown Company';
        try {
            const titleEl = await page.$('h1.job-details-jobs-unified-top-card__job-title');
            if (titleEl) finalJobTitle = await titleEl.innerText();
            const companyEl = await page.$('a.job-details-jobs-unified-top-card__company-name');
            if (companyEl) finalCompany = await companyEl.innerText();
        } catch(e) {}

        // Click Easy Apply
        const easyApplyBtn = await page.$('button:has-text("Easy Apply")');
        if (!easyApplyBtn) {
            await browser.close();
            return res.status(400).json({ error: 'No Easy Apply button found! This job may not support Easy Apply.' });
        }

        await easyApplyBtn.click();
        console.log('✅ Easy Apply clicked!');
        await page.waitForTimeout(2000);

        // Fill phone if needed
        const phoneInput = await page.$('input[id*="phoneNumber"]');
        if (phoneInput) await phoneInput.fill('9310709199');

        // Navigate through form
        let submitted = false;
        for (let i = 0; i < 8; i++) {
            await page.waitForTimeout(2000);

            const submitBtn = await page.$('button:has-text("Submit application")');
            if (submitBtn) {
                await submitBtn.click();
                submitted = true;
                console.log('✅ Application submitted!');
                break;
            }

            const nextBtn = await page.$('button:has-text("Next")');
            const reviewBtn = await page.$('button:has-text("Review")');
            const continueBtn = await page.$('button:has-text("Continue")');

            if (nextBtn) { await nextBtn.click(); }
            else if (reviewBtn) { await reviewBtn.click(); }
            else if (continueBtn) { await continueBtn.click(); }
            else break;
        }

        await page.waitForTimeout(2000);
        await browser.close();

        // Save to tracker
        if (submitted) {
            try {
                await fetch('http://localhost:8080/api/applications', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        companyName: finalCompany,
                        jobTitle: finalJobTitle,
                        jobUrl: jobUrl,
                        status: 'APPLIED'
                    })
                });
                console.log('✅ Saved to tracker!');
            } catch(e) { console.log('Tracker save failed:', e.message); }

            return res.json({ success: true, message: `✅ Applied to ${finalJobTitle} at ${finalCompany}! Saved to tracker.` });
        } else {
            return res.json({ success: false, message: '⚠️ Could not auto-submit. Try manually reviewing the form.' });
        }

    } catch (error) {
        try { await browser.close(); } catch(e) {}
        return res.status(500).json({ error: error.message });
    }
});

// Health check
app.get('/health', (req, res) => {
    res.json({ status: 'Playwright service running on port 3002!' });
});

// Auto Connect
app.post('/connect', async (req, res) => {
    const { email, password, searchQuery, message, maxConnections } = req.body;

    if (!email || !password || !searchQuery) {
        return res.status(400).json({ error: 'email, password, searchQuery required' });
    }

    const browser = await chromium.launch({ headless: false, slowMo: 100 });
    const context = await browser.newContext({
        userAgent: 'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36'
    });
    const page = await context.newPage();
    const connected = [];

    try {
        await linkedinLogin(page, email, password);

        const searchUrl = `https://www.linkedin.com/search/results/people/?keywords=${encodeURIComponent(searchQuery)}&network=%5B%22S%22%2C%22O%22%5D`;
        await page.goto(searchUrl, { waitUntil: 'domcontentloaded' });
        await page.waitForTimeout(3000);

        const limit = maxConnections || 10;
        let count = 0;
        const connectButtons = await page.$$('button:has-text("Connect")');
        console.log(`Found ${connectButtons.length} connect buttons`);

        for (const btn of connectButtons) {
            if (count >= limit) break;
            try {
                await btn.click();
                await page.waitForTimeout(2000);

                if (message) {
                    const addNoteBtn = await page.$('button:has-text("Add a note")');
                    if (addNoteBtn) {
                        await addNoteBtn.click();
                        await page.waitForTimeout(1000);
                        const noteInput = await page.$('textarea[name="message"]');
                        if (noteInput) await noteInput.fill(message);
                    }
                }

                const sendBtn = await page.$('button:has-text("Send")');
                if (sendBtn) {
                    await sendBtn.click();
                    count++;
                    connected.push({ status: 'sent', count });
                    console.log(`✅ Connection ${count} sent!`);
                    await page.waitForTimeout(3000);
                } else {
                    const dismissBtn = await page.$('button:has-text("Dismiss")');
                    if (dismissBtn) await dismissBtn.click();
                }
            } catch (err) { console.log('Skip one:', err.message); }
        }

        await browser.close();
        return res.json({ success: true, message: `✅ Sent ${count} connection requests!`, count, connected });

    } catch (error) {
        try { await browser.close(); } catch(e) {}
        return res.status(500).json({ error: error.message });
    }
});

app.listen(3002, () => {
    console.log('🚀 Playwright service running on port 3002');
});