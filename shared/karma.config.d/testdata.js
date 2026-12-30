// The tests in the browser load the files in testdata from the server of Karma. This file becomes a part of
// build/js/packages/berlin-vegan-app-shared-test/karma.conf.js.
const testData = require("path").resolve(__dirname, "../../../../testdata");
config.files.push({ pattern: testData + "/*.json", included: false, watched: false });
config.proxies["/testdata/"] = "/absolute" + testData + "/";
